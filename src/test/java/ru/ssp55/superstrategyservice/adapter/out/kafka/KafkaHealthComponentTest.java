package ru.ssp55.superstrategyservice.adapter.out.kafka;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.DescribeClusterOptions;
import org.apache.kafka.clients.admin.DescribeClusterResult;
import org.apache.kafka.common.KafkaFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaAdmin;
import ru.ssp55.superstrategyservice.adapter.out.kafka.KafkaHealthComponent;
import ru.ssp55.superstrategyservice.core.health.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.core.health.ServiceComponentStatus;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KafkaHealthComponentTest {

    @Test
    void returnsUpAndClosesClientWhenBrokerIsReachable() throws Exception {
        KafkaAdmin kafkaAdmin = mock(KafkaAdmin.class);
        when(kafkaAdmin.getConfigurationProperties()).thenReturn(Map.of("bootstrap.servers", "omsu.7bits.it:9094"));

        AdminClient adminClient = mock(AdminClient.class);
        DescribeClusterResult clusterResult = mock(DescribeClusterResult.class);
        @SuppressWarnings("unchecked")
        KafkaFuture<String> clusterIdFuture = mock(KafkaFuture.class);
        when(adminClient.describeCluster(any(DescribeClusterOptions.class))).thenReturn(clusterResult);
        when(clusterResult.clusterId()).thenReturn(clusterIdFuture);
        when(clusterIdFuture.get(anyLong(), any(TimeUnit.class))).thenReturn("cluster-1");

        var component = new KafkaHealthComponent(kafkaAdmin, 2000, configs -> adminClient);

        assertThat(component.getComponentName()).isEqualTo("messageBroker");
        ServiceComponentHealth health = component.checkHealth();
        assertThat(health.status()).isEqualTo(ServiceComponentStatus.UP);
        assertThat(health.details()).isNull();
        verify(adminClient).close();
    }

    @Test
    void returnsDownWithoutLeakingDetailsWhenBrokerCheckFails() throws Exception {
        KafkaAdmin kafkaAdmin = mock(KafkaAdmin.class);
        when(kafkaAdmin.getConfigurationProperties()).thenReturn(Map.of());

        AdminClient adminClient = mock(AdminClient.class);
        DescribeClusterResult clusterResult = mock(DescribeClusterResult.class);
        @SuppressWarnings("unchecked")
        KafkaFuture<String> clusterIdFuture = mock(KafkaFuture.class);
        when(adminClient.describeCluster(any(DescribeClusterOptions.class))).thenReturn(clusterResult);
        when(clusterResult.clusterId()).thenReturn(clusterIdFuture);
        when(clusterIdFuture.get(anyLong(), any(TimeUnit.class)))
                .thenThrow(new ExecutionException(new RuntimeException("secret password=top-secret")));

        var component = new KafkaHealthComponent(kafkaAdmin, 2000, configs -> adminClient);

        ServiceComponentHealth health = component.checkHealth();
        assertThat(health.status()).isEqualTo(ServiceComponentStatus.DOWN);
        assertThat(health.details()).isEqualTo("broker unavailable");
        assertThat(health.details()).doesNotContain("secret", "password", "top-secret");
        verify(adminClient).close();
    }

    @Test
    void returnsUnknownAndRestoresInterruptFlagWhenInterrupted() throws Exception {
        KafkaAdmin kafkaAdmin = mock(KafkaAdmin.class);
        when(kafkaAdmin.getConfigurationProperties()).thenReturn(Map.of());

        AdminClient adminClient = mock(AdminClient.class);
        DescribeClusterResult clusterResult = mock(DescribeClusterResult.class);
        @SuppressWarnings("unchecked")
        KafkaFuture<String> clusterIdFuture = mock(KafkaFuture.class);
        when(adminClient.describeCluster(any(DescribeClusterOptions.class))).thenReturn(clusterResult);
        when(clusterResult.clusterId()).thenReturn(clusterIdFuture);
        when(clusterIdFuture.get(anyLong(), any(TimeUnit.class)))
                .thenThrow(new InterruptedException("interrupted"));

        var component = new KafkaHealthComponent(kafkaAdmin, 2000, configs -> adminClient);

        try {
            ServiceComponentHealth health = component.checkHealth();
            assertThat(health.status()).isEqualTo(ServiceComponentStatus.UNKNOWN);
            assertThat(health.details()).isEqualTo("health check interrupted");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }
}
