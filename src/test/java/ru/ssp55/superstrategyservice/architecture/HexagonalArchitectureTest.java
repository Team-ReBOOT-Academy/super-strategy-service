package ru.ssp55.superstrategyservice.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Автоматическая проверка инвариантов ядерной архитектуры ({@code core -> port -> application -> adapter -> config}).
 */
class HexagonalArchitectureTest {

    private static final Path MAIN_ROOT = Path.of("src/main/java/ru/ssp55/superstrategyservice");
    private static final String BASE_PKG = "ru.ssp55.superstrategyservice.";
    private static final Pattern IMPORT_PATTERN = Pattern.compile("^import\\s+(?:static\\s+)?([\\w.]+);", Pattern.MULTILINE);

    private static final List<String> FORBIDDEN_FRAMEWORKS_IN_INNER_LAYERS = List.of(
            "org.springframework",
            "jakarta.persistence",
            "org.apache.kafka",
            "com.fasterxml.jackson",
            "tools.jackson"
    );

    @Test
    void allProductionClassesFollowLayerStructureAndDependencyRule() throws IOException {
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
                violations.add(rel + ": InMemory-реализации для тестов не должны находиться в src/main/java");
            }

            String layer = rel.contains("/") ? rel.substring(0, rel.indexOf('/')) : "";
            if (!List.of("core", "port", "application", "adapter", "config").contains(layer)) {
                violations.add(rel + ": файл должен находиться внутри слоёв core, port, application, adapter или config");
                continue;
            }

            if ("port".equals(layer)) {
                if (!rel.startsWith("port/in/") && !rel.startsWith("port/out/")) {
                    violations.add(rel + ": порты должны находиться строго в port/in или port/out");
                }
                if (!content.contains("public interface ")) {
                    violations.add(rel + ": в слое port допускаются только публичные интерфейсы");
                }
            }

            if ("adapter".equals(layer)
                    && !rel.startsWith("adapter/in/")
                    && !rel.startsWith("adapter/out/")
                    && !rel.startsWith("adapter/common/")) {
                violations.add(rel + ": адаптеры должны находиться в adapter/in, adapter/out или adapter/common");
            }

            List<String> imports = extractImports(content);
            for (String imp : imports) {
                switch (layer) {
                    case "core" -> {
                        checkNoFramework(rel, imp, violations);
                        checkNoProjectLayer(rel, imp, List.of("port", "application", "adapter", "config"), violations);
                    }
                    case "port" -> {
                        checkNoFramework(rel, imp, violations);
                        checkNoProjectLayer(rel, imp, List.of("application", "adapter", "config"), violations);
                    }
                    case "application" -> {
                        checkNoFramework(rel, imp, violations);
                        checkNoProjectLayer(rel, imp, List.of("adapter", "config"), violations);
                    }
                    case "adapter" -> {
                        checkNoProjectLayer(rel, imp, List.of("config"), violations);
                        if (rel.startsWith("adapter/in/")) {
                            checkNoAdapterSubpackage(rel, imp, "out", violations);
                        } else if (rel.startsWith("adapter/out/")) {
                            checkNoAdapterSubpackage(rel, imp, "in", violations);
                        } else if (rel.startsWith("adapter/common/")) {
                            checkNoAdapterSubpackage(rel, imp, "in", violations);
                            checkNoAdapterSubpackage(rel, imp, "out", violations);
                        }
                    }
                    default -> {
                        // config является Composition Root и имеет право связывать все слои
                    }
                }
            }
        }

        assertThat(violations).isEmpty();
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
        for (String prefix : FORBIDDEN_FRAMEWORKS_IN_INNER_LAYERS) {
            if (imp.startsWith(prefix + ".") || imp.equals(prefix)) {
                violations.add(file + ": внутренний слой не может импортировать фреймворк " + imp);
            }
        }
    }

    private static void checkNoProjectLayer(
            String file,
            String imp,
            List<String> forbiddenLayers,
            List<String> violations
    ) {
        if (!imp.startsWith(BASE_PKG)) {
            return;
        }
        String rest = imp.substring(BASE_PKG.length());
        String targetLayer = rest.contains(".") ? rest.substring(0, rest.indexOf('.')) : rest;
        if (forbiddenLayers.contains(targetLayer)) {
            violations.add(file + ": нарушение правила зависимостей — запрещённый импорт " + imp);
        }
    }

    private static void checkNoAdapterSubpackage(
            String file,
            String imp,
            String forbiddenSub,
            List<String> violations
    ) {
        String forbiddenPrefix = BASE_PKG + "adapter." + forbiddenSub + ".";
        if (imp.startsWith(forbiddenPrefix)) {
            violations.add(file + ": адаптеры разных направлений не должны зависеть друг от друга (" + imp + ")");
        }
    }
}
