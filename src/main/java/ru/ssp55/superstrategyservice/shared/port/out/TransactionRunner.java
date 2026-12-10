package ru.ssp55.superstrategyservice.shared.port.out;

import java.util.function.Supplier;

/**
 * Прикладной порт выполнения операции в рамках транзакции хранилища.
 */
@FunctionalInterface
public interface TransactionRunner {

    <T> T executeInTransaction(Supplier<T> action);

    default void runInTransaction(Runnable action) {
        executeInTransaction(() -> {
            action.run();
            return null;
        });
    }

    static TransactionRunner direct() {
        return new TransactionRunner() {
            @Override
            public <T> T executeInTransaction(Supplier<T> action) {
                return action.get();
            }
        };
    }
}
