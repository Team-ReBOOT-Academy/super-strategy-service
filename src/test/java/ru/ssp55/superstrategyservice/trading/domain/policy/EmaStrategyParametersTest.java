package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;
import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.support.InMemoryStrategyStateStore;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmaStrategyParametersTest {

    @Test
    void validatesParameterInvariantsAndExposesWindowSize() {
        EmaStrategyParameters defaults = EmaStrategyParameters.defaults();
        assertThat(defaults.fastPeriod()).isEqualTo(9);
        assertThat(defaults.slowPeriod()).isEqualTo(21);
        assertThat(defaults.windowSize()).isEqualTo(21);
        assertThat(defaults.defaultLots()).isEqualTo(1);
        assertThat(defaults.confidenceScale()).isEqualTo(200.0);

        assertThatThrownBy(() -> new EmaStrategyParameters(1, 21, 1, 200.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EmaStrategyParameters(9, 9, 1, 200.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EmaStrategyParameters(9, 21, 0, 200.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EmaStrategyParameters(9, 21, 1, 0.0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void isolatesStateInMemoryByRunIdAndInstrument() {
        var store = new InMemoryStrategyStateStore();
        var sberRun1 = new CandleStreamKey("run-1", "SBER");
        var gazpRun1 = new CandleStreamKey("run-1", "GAZP");
        var sberRun2 = new CandleStreamKey("run-2", "SBER");

        var state1 = new StreamIndicatorState(
                sberRun1, LocalDate.of(2026, 4, 1), 1L,
                List.of(new BigDecimal("280.00")), null, null, null, null
        );
        var state2 = new StreamIndicatorState(
                gazpRun1, LocalDate.of(2026, 4, 1), 1L,
                List.of(new BigDecimal("135.00")), null, null, null, null
        );

        store.save(state1);
        store.save(state2);

        assertThat(store.findByStreamKey(sberRun1)).contains(state1);
        assertThat(store.findByStreamKey(gazpRun1)).contains(state2);
        assertThat(store.findByStreamKey(sberRun2)).isEmpty();
    }
}
