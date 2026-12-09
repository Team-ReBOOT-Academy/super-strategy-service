package ru.ssp55.superstrategyservice.shared.adapter.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DotEnvEnvironmentPostProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesUtf8CyrillicCommentsExportsAndQuotedValues() throws Exception {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(
                envFile,
                """
                # Комментарий
                
                ACCOUNT_NAME=Плоцкий Роман
                export GROUP_ID="МПБ-401"
                STRATEGY_DESCRIPTION='Стратегия (9/21)'
                EMPTY_VAL=
                """,
                StandardCharsets.UTF_8
        );

        Map<String, Object> parsed = DotEnvEnvironmentPostProcessor.parseDotEnv(envFile);

        assertThat(parsed)
                .containsEntry("ACCOUNT_NAME", "Плоцкий Роман")
                .containsEntry("GROUP_ID", "МПБ-401")
                .containsEntry("STRATEGY_DESCRIPTION", "Стратегия (9/21)")
                .containsEntry("EMPTY_VAL", "");
    }

    @Test
    void registersDotEnvAfterSystemEnvironmentSoOsEnvTakesPrecedence() {
        var env = new StandardEnvironment();
        env.getPropertySources().replace(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new MapPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                        Map.of("GROUP_ID", "OVERRIDE-FROM-OS")
                )
        );

        DotEnvEnvironmentPostProcessor.registerPropertySource(
                env,
                Map.of(
                        "GROUP_ID", "МПБ-401",
                        "ACCOUNT_NAME", "Плоцкий Роман"
                )
        );

        assertThat(env.getProperty("GROUP_ID")).isEqualTo("OVERRIDE-FROM-OS");
        assertThat(env.getProperty("ACCOUNT_NAME")).isEqualTo("Плоцкий Роман");
    }
}
