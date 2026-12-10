package ru.ssp55.superstrategyservice.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Автоматическая проверка архитектуры DDD:
 * 1) Изоляция ограниченных контекстов ({@code shared}, {@code health}, {@code registration}, {@code trading});
 * 2) Гексагональные слои внутри каждого контекста ({@code domain -> port -> application -> adapter -> config});
 * 3) Отсутствие фреймворков во внутренних слоях и тестовых {@code InMemory*} в {@code src/main/java}.
 */
class DddArchitectureTest {

    private static final Path MAIN_ROOT = Path.of("src/main/java/ru/ssp55/superstrategyservice");
    private static final String BASE_PKG = "ru.ssp55.superstrategyservice.";
    private static final Pattern IMPORT_PATTERN = Pattern.compile("^import\\s+(?:static\\s+)?([\\w.]+);", Pattern.MULTILINE);

    private static final Set<String> BOUNDED_CONTEXTS = Set.of("shared", "health", "registration", "trading");
    private static final Set<String> HEXAGONAL_SLICES = Set.of("domain", "port", "application", "adapter", "config");

    private static final List<String> FORBIDDEN_FRAMEWORKS_IN_INNER_SLICES = List.of(
            "org.springframework",
            "jakarta.persistence",
            "org.apache.kafka",
            "com.fasterxml.jackson",
            "tools.jackson"
    );

    @Test
    void allProductionClassesRespectBoundedContextsAndHexagonalLayers() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(MAIN_ROOT)) {
            files = walk.filter(p -> p.toString().endsWith(".java"))
                    .sorted()
                    .toList();
        }
        assertThat(files).isNotEmpty();

        List<String> violations = new ArrayList<>();

        for (Path file : files) {
            String rel = MAIN_ROOT.relativize(file).toString().replace('\\', '/');
            if ("SuperStrategyServiceApplication.java".equals(rel)) {
                continue;
            }

            String content = Files.readString(file, StandardCharsets.UTF_8);
            String fileName = file.getFileName().toString();
            if (fileName.startsWith("InMemory")) {
                violations.add(rel + ": InMemory-заглушки для тестов не должны находиться в src/main/java");
            }

            String[] segments = rel.split("/");
            if (segments.length < 3 || !BOUNDED_CONTEXTS.contains(segments[0])) {
                violations.add(rel + ": класс должен находиться в одном из DDD-контекстов: shared, health, registration, trading");
                continue;
            }
            String context = segments[0];
            String slice = segments[1];
            if (!HEXAGONAL_SLICES.contains(slice)) {
                violations.add(rel + ": внутри контекста '" + context
                        + "' допустимы только слои domain, port, application, adapter или config");
                continue;
            }

            String subPath = rel.substring(context.length() + 1);
            if ("port".equals(slice)) {
                if (!subPath.startsWith("port/in/") && !subPath.startsWith("port/out/")) {
                    violations.add(rel + ": порты должны находиться строго в port/in или port/out");
                }
                if (!content.contains("public interface ")) {
                    violations.add(rel + ": в слое port допускаются только публичные интерфейсы");
                }
            }

            if ("adapter".equals(slice)
                    && !subPath.startsWith("adapter/in/")
                    && !subPath.startsWith("adapter/out/")
                    && !subPath.startsWith("adapter/common/")) {
                violations.add(rel + ": адаптеры должны находиться в adapter/in, adapter/out или adapter/common");
            }

            for (String imp : extractImports(content)) {
                checkBoundedContextBoundary(rel, context, slice, imp, violations);
                checkHexagonalSliceRule(rel, subPath, slice, imp, violations);
            }
        }

        assertThat(violations).isEmpty();
    }

    private static void checkBoundedContextBoundary(
            String file,
            String sourceContext,
            String sourceSlice,
            String imp,
            List<String> violations
    ) {
        if (!imp.startsWith(BASE_PKG)) {
            return;
        }
        String rest = imp.substring(BASE_PKG.length());
        String targetContext = rest.contains(".") ? rest.substring(0, rest.indexOf('.')) : rest;
        if (targetContext.equals(sourceContext) || "shared".equals(targetContext)) {
            return;
        }

        switch (sourceContext) {
            case "shared" -> violations.add(file + ": Shared Kernel не может зависеть от контекста '" + targetContext + "' (" + imp + ")");
            case "health" -> violations.add(file + ": контекст health не может зависеть от '" + targetContext + "' (" + imp + ")");
            case "registration" -> violations.add(file + ": контекст registration не может зависеть от '" + targetContext + "' (" + imp + ")");
            case "trading" -> {
                if ("health".equals(targetContext)) {
                    violations.add(file + ": контекст trading не может зависеть от health (" + imp + ")");
                }
                if ("registration".equals(targetContext) && !"config".equals(sourceSlice)) {
                    violations.add(file + ": кросс-контекстный мост из trading к registration разрешён только в trading/config (" + imp + ")");
                }
            }
            default -> violations.add(file + ": неизвестный контекст " + sourceContext);
        }
    }

    private static void checkHexagonalSliceRule(
            String file,
            String subPath,
            String slice,
            String imp,
            List<String> violations
    ) {
        switch (slice) {
            case "domain" -> {
                checkNoFramework(file, imp, violations);
                checkNoProjectSlice(file, imp, List.of("port", "application", "adapter", "config"), violations);
            }
            case "port" -> {
                checkNoFramework(file, imp, violations);
                checkNoProjectSlice(file, imp, List.of("application", "adapter", "config"), violations);
            }
            case "application" -> {
                checkNoFramework(file, imp, violations);
                checkNoProjectSlice(file, imp, List.of("adapter", "config"), violations);
            }
            case "adapter" -> {
                checkNoProjectSlice(file, imp, List.of("config"), violations);
                if (subPath.startsWith("adapter/in/")) {
                    checkNoAdapterDirection(file, imp, "out", violations);
                } else if (subPath.startsWith("adapter/out/")) {
                    checkNoAdapterDirection(file, imp, "in", violations);
                } else if (subPath.startsWith("adapter/common/")) {
                    checkNoAdapterDirection(file, imp, "in", violations);
                    checkNoAdapterDirection(file, imp, "out", violations);
                }
            }
            default -> {
                // config является Composition Root контекста
            }
        }
    }

    private static List<String> extractImports(String content) {
        List<String> result = new ArrayList<>();
        Matcher matcher = IMPORT_PATTERN.matcher(content);
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        return result;
    }

    private static void checkNoFramework(String file, String imp, List<String> violations) {
        for (String prefix : FORBIDDEN_FRAMEWORKS_IN_INNER_SLICES) {
            if (imp.startsWith(prefix + ".") || imp.equals(prefix)) {
                violations.add(file + ": внутренний слой DDD не может импортировать фреймворк " + imp);
            }
        }
    }

    private static void checkNoProjectSlice(
            String file,
            String imp,
            List<String> forbiddenSlices,
            List<String> violations
    ) {
        if (!imp.startsWith(BASE_PKG)) {
            return;
        }
        String rest = imp.substring(BASE_PKG.length());
        String[] parts = rest.split("\\.");
        if (parts.length < 2) {
            return;
        }
        String targetSlice = parts[1];
        if (forbiddenSlices.contains(targetSlice)) {
            violations.add(file + ": нарушение правила зависимостей — запрещённый импорт " + imp);
        }
    }

    private static void checkNoAdapterDirection(
            String file,
            String imp,
            String forbiddenDirection,
            List<String> violations
    ) {
        if (!imp.startsWith(BASE_PKG)) {
            return;
        }
        String rest = imp.substring(BASE_PKG.length());
        String[] parts = rest.split("\\.");
        if (parts.length >= 3 && "adapter".equals(parts[1]) && forbiddenDirection.equals(parts[2])) {
            violations.add(file + ": адаптеры разных направлений не должны зависеть друг от друга (" + imp + ")");
        }
    }
}
