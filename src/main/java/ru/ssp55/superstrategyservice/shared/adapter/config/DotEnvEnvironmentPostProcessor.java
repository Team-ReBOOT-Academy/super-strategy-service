package ru.ssp55.superstrategyservice.shared.adapter.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Загружает локальный {@code .env} в кодировке UTF-8 (в отличие от {@code .properties} с ISO-8859-1),
 * не перекрывая переменные окружения ОС/Docker и тестовые свойства.
 */
public class DotEnvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY_SOURCE_NAME = "dotenv";
    private static final String DEFAULT_DOTENV_FILE = ".env";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path dotEnvPath = Path.of(DEFAULT_DOTENV_FILE);
        if (!Files.isRegularFile(dotEnvPath)) {
            return;
        }
        Map<String, Object> values = parseDotEnv(dotEnvPath);
        if (values.isEmpty()) {
            return;
        }
        registerPropertySource(environment, values);
    }

    static void registerPropertySource(ConfigurableEnvironment environment, Map<String, Object> values) {
        MutablePropertySources propertySources = environment.getPropertySources();
        var source = new MapPropertySource(PROPERTY_SOURCE_NAME, values);
        if (propertySources.contains(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)) {
            propertySources.addAfter(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, source);
        } else {
            propertySources.addLast(source);
        }
    }

    static Map<String, Object> parseDotEnv(Path path) {
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            Map<String, Object> values = new LinkedHashMap<>();
            for (String rawLine : lines) {
                String line = rawLine.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring("export ".length()).stripLeading();
                }
                int eqIndex = line.indexOf('=');
                if (eqIndex <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIndex).strip();
                String value = stripMatchingQuotes(line.substring(eqIndex + 1).strip());
                if (!key.isEmpty()) {
                    values.put(key, value);
                }
            }
            return values;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read .env file in UTF-8", e);
        }
    }

    private static String stripMatchingQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}
