package ru.ssp55.superstrategyservice.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import ru.ssp55.superstrategyservice.shared.adapter.out.persistence.SpringTransactionRunner;
import ru.ssp55.superstrategyservice.shared.port.out.TransactionRunner;

/**
 * Конфигурация базового транзакционного механизма, используемого контекстами сервиса.
 */
@Configuration
public class SharedPersistenceConfig {

    @Bean
    public TransactionRunner transactionRunner(PlatformTransactionManager transactionManager) {
        return new SpringTransactionRunner(transactionManager);
    }
}
