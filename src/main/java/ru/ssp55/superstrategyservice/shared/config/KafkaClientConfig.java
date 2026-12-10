package ru.ssp55.superstrategyservice.shared.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.config.SslConfigs;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.util.StringUtils;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaConnectionProperties;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaTopicProperties;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Конфигурация транспортного слоя Kafka: SASL_SSL / SCRAM-SHA-256,
 * ручное подтверждение оффсетов и устойчивость к временной недоступности брокера.
 */
@Slf4j
@Configuration
@ConditionalOnKafkaEnabled
@EnableConfigurationProperties({KafkaConnectionProperties.class, KafkaTopicProperties.class})
public class KafkaClientConfig {

    private static final int ADMIN_REQUEST_TIMEOUT_MS = 3000;

    @Bean
    public KafkaAdmin kafkaAdmin(KafkaConnectionProperties properties) {
        log.info(
                "Kafka integration enabled: bootstrapServers={}, securityProtocol={}, groupId={}",
                properties.bootstrapServers(),
                properties.securityProtocol(),
                properties.groupId()
        );
        Map<String, Object> configs = buildCommonConfigs(properties);
        configs.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, ADMIN_REQUEST_TIMEOUT_MS);
        KafkaAdmin admin = new KafkaAdmin(configs);
        admin.setAutoCreate(false);
        admin.setFatalIfBrokerNotAvailable(false);
        return admin;
    }

    @Bean
    public ProducerFactory<String, String> producerFactory(KafkaConnectionProperties properties) {
        return new DefaultKafkaProducerFactory<>(buildProducerConfigs(properties));
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, String> consumerFactory(KafkaConnectionProperties properties) {
        return new DefaultKafkaConsumerFactory<>(buildConsumerConfigs(properties));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
        factory.getContainerProperties().setMissingTopicsFatal(false);
        return factory;
    }

    static Map<String, Object> buildCommonConfigs(KafkaConnectionProperties properties) {
        Map<String, Object> configs = new HashMap<>();
        if (StringUtils.hasText(properties.bootstrapServers())) {
            configs.put(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, properties.bootstrapServers());
        }

        String protocol = properties.securityProtocol();
        if (StringUtils.hasText(protocol) && !"PLAINTEXT".equalsIgnoreCase(protocol)) {
            String normalizedProtocol = protocol.toUpperCase(Locale.ROOT);
            configs.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, normalizedProtocol);
            if (normalizedProtocol.contains("SSL")) {
                configs.put(SslConfigs.SSL_ENDPOINT_IDENTIFICATION_ALGORITHM_CONFIG, "https");
            }
            if (normalizedProtocol.contains("SASL")) {
                String mechanism = StringUtils.hasText(properties.saslMechanism())
                        ? properties.saslMechanism()
                        : "SCRAM-SHA-256";
                configs.put(SaslConfigs.SASL_MECHANISM, mechanism);
                configs.put(
                        SaslConfigs.SASL_JAAS_CONFIG,
                        buildScramJaasConfig(properties.username(), properties.password())
                );
            }
        }
        return configs;
    }

    static Map<String, Object> buildProducerConfigs(KafkaConnectionProperties properties) {
        Map<String, Object> configs = buildCommonConfigs(properties);
        configs.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configs.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configs.put(ProducerConfig.ACKS_CONFIG, "all");
        configs.put(ProducerConfig.LINGER_MS_CONFIG, 10);
        configs.put(ProducerConfig.BATCH_SIZE_CONFIG, 65536);
        configs.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 15000);
        configs.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 30000);
        return configs;
    }

    static Map<String, Object> buildConsumerConfigs(KafkaConnectionProperties properties) {
        Map<String, Object> configs = buildCommonConfigs(properties);
        if (StringUtils.hasText(properties.groupId())) {
            configs.put(ConsumerConfig.GROUP_ID_CONFIG, properties.groupId());
        }
        String autoOffsetReset = StringUtils.hasText(properties.autoOffsetReset())
                ? properties.autoOffsetReset()
                : "earliest";
        configs.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, autoOffsetReset);
        configs.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        configs.put(ConsumerConfig.ALLOW_AUTO_CREATE_TOPICS_CONFIG, false);
        configs.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configs.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return configs;
    }

    private static String buildScramJaasConfig(String username, String password) {
        return "org.apache.kafka.common.security.scram.ScramLoginModule required "
                + "username=" + quoteJaasValue(username)
                + " password=" + quoteJaasValue(password) + ";";
    }

    private static String quoteJaasValue(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
