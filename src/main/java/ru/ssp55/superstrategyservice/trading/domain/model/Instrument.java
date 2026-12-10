package ru.ssp55.superstrategyservice.trading.domain.model;

/**
 * Value Object финансового инструмента из события закрытой свечи.
 */
public record Instrument(
        String ticker,
        String figi,
        String currency,
        int lotSize
) {

    public Instrument {
        if (ticker == null || ticker.isBlank()) {
            throw new IllegalArgumentException("ticker must not be blank");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("currency must not be blank");
        }
        if (lotSize <= 0) {
            throw new IllegalArgumentException("lotSize must be positive");
        }
        ticker = ticker.trim();
        figi = figi == null ? "" : figi.trim();
        currency = currency.trim();
    }
}
