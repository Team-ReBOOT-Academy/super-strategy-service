package ru.ssp55.superstrategyservice.adapter.out.persistence;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.adapter.out.persistence.DatabaseHealthComponent;
import ru.ssp55.superstrategyservice.core.health.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.core.health.ServiceComponentStatus;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DatabaseHealthComponentTest {

    @Test
    void returnsUpWhenConnectionIsValid() throws SQLException {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);

        var component = new DatabaseHealthComponent(dataSource, 2);

        assertThat(component.getComponentName()).isEqualTo("database");
        ServiceComponentHealth health = component.checkHealth();
        assertThat(health.status()).isEqualTo(ServiceComponentStatus.UP);
        assertThat(health.details()).isNull();
        verify(connection).close();
    }

    @Test
    void returnsDownWhenConnectionValidationReturnsFalse() throws SQLException {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(false);

        var component = new DatabaseHealthComponent(dataSource, 2);

        ServiceComponentHealth health = component.checkHealth();
        assertThat(health.status()).isEqualTo(ServiceComponentStatus.DOWN);
        assertThat(health.details()).isEqualTo("connection validation failed");
        verify(connection).close();
    }

    @Test
    void returnsDownWithoutSensitiveDetailsWhenSqlExceptionThrown() throws SQLException {
        DataSource dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenThrow(new SQLException("jdbc:secret password=abc"));

        var component = new DatabaseHealthComponent(dataSource, 2);

        ServiceComponentHealth health = component.checkHealth();
        assertThat(health.status()).isEqualTo(ServiceComponentStatus.DOWN);
        assertThat(health.details()).isEqualTo("connection unavailable");
        assertThat(health.details()).doesNotContain("secret", "password", "abc");
    }
}
