package ru.ssp55.superstrategyservice.health.adapter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import ru.ssp55.superstrategyservice.health.app.ServiceComponent;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.kafka.enabled=true",
        "app.kafka.bootstrap-servers=127.0.0.1:19092",
        "app.kafka.security-protocol=PLAINTEXT",
        "app.health.kafka.validation-timeout-ms=500",
        "app.platform.identity.secret-key=test-key",
        "spring.kafka.listener.auto-startup=false"
})
class KafkaHealthWiringTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void registersKafkaHealthComponentWhenKafkaIsConfigured() {
        Map<String, ServiceComponent> components = applicationContext.getBeansOfType(ServiceComponent.class);

        assertThat(components.values())
                .extracting(ServiceComponent::getComponentName)
                .containsExactly("messageBroker");
    }
}
