package ru.ssp55.superstrategyservice.shared.adapter.out.persistence;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.ssp55.superstrategyservice.shared.port.out.TransactionRunner;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Реализация {@link TransactionRunner} поверх Spring {@link TransactionTemplate}.
 */
public class SpringTransactionRunner implements TransactionRunner {

    private final TransactionTemplate transactionTemplate;

    public SpringTransactionRunner(PlatformTransactionManager transactionManager) {
        Objects.requireNonNull(transactionManager, "transactionManager must not be null");
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T executeInTransaction(Supplier<T> action) {
        Objects.requireNonNull(action, "action must not be null");
        return transactionTemplate.execute(status -> action.get());
    }
}
