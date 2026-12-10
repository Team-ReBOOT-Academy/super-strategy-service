package ru.ssp55.superstrategyservice.shared.config;

import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.config.SslConfigs;
import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaConnectionProperties;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaClientConfigTest {

    @Test
    void buildsSaslSslCommonConfigsWithHostnameVerificationAndEscapedJaas() {
        var properties = new KafkaConnectionProperties(
                true,
                "omsu.7bits.it:9094",
                "SASL_SSL",
                "SCRAM-SHA-256",
                "user\"name",
                "sec\\ret\"pass",
                "super-strategy-plotskiy-v1",
                "earliest"
        );

        Map<String, Object> configs = KafkaClientConfig.buildCommonConfigs(properties);

        assertThat(configs)
                .containsEntry(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, "omsu.7bits.it:9094")
                .containsEntry(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, "SASL_SSL")
                .containsEntry(SslConfigs.SSL_ENDPOINT_IDENTIFICATION_ALGORITHM_CONFIG, "https")
                .containsEntry(SaslConfigs.SASL_MECHANISM, "SCRAM-SHA-256");

        String jaas = (String) configs.get(SaslConfigs.SASL_JAAS_CONFIG);
        assertThat(jaas)
                .startsWith("org.apache.kafka.common.security.scram.ScramLoginModule required ")
                .contains("username=\"user\\\"name\"")
                .contains("password=\"sec\\\\ret\\\"pass\"");
    }

    @Test
    void omitsSaslAndSslPropertiesInPlaintextMode() {
        var properties = new KafkaConnectionProperties(
                true,
                "localhost:9092",
                "PLAINTEXT",
                "SCRAM-SHA-256",
                "",
                "",
                "test-group",
                "earliest"
        );

        Map<String, Object> configs = KafkaClientConfig.buildCommonConfigs(properties);

        assertThat(configs)
                .containsEntry(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092")
                .doesNotContainKeys(
                        CommonClientConfigs.SECURITY_PROTOCOL_CONFIG,
                        SslConfigs.SSL_ENDPOINT_IDENTIFICATION_ALGORITHM_CONFIG,
                        SaslConfigs.SASL_MECHANISM,
                        SaslConfigs.SASL_JAAS_CONFIG
                );
    }

    @Test
    void buildsConsumerAndProducerConfigsWithManualCommitAndAllAcks() {
        var properties = new KafkaConnectionProperties(
                true,
                "omsu.7bits.it:9094",
                "SASL_SSL",
                "SCRAM-SHA-256",
                "key",
                "secret",
                "unique-student-group",
                "earliest"
        );

        Map<String, Object> consumer = KafkaClientConfig.buildConsumerConfigs(properties);
        assertThat(consumer)
                .containsEntry(ConsumerConfig.GROUP_ID_CONFIG, "unique-student-group")
                .containsEntry(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
                .containsEntry(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false)
                .containsEntry(ConsumerConfig.ALLOW_AUTO_CREATE_TOPICS_CONFIG, false);

        Map<String, Object> producer = KafkaClientConfig.buildProducerConfigs(properties);
        assertThat(producer)
                .containsEntry(ProducerConfig.ACKS_CONFIG, "all")
                .containsEntry(ProducerConfig.LINGER_MS_CONFIG, 10)
                .containsEntry(ProducerConfig.BATCH_SIZE_CONFIG, 65536);
    }

    @Test
    void masksCredentialsInToString() {
        var properties = new KafkaConnectionProperties(
                true,
                "omsu.7bits.it:9094",
                "SASL_SSL",
                "SCRAM-SHA-256",
                "my-secret-key",
                "my-kafka-password",
                "unique-student-group",
                "earliest"
        );

        String formatted = properties.toString();
        assertThat(formatted)
                .contains("omsu.7bits.it:9094")
                .contains("unique-student-group")
                .doesNotContain("my-secret-key")
                .doesNotContain("my-kafka-password");
    }
}
