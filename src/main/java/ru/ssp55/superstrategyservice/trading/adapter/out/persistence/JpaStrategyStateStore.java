package ru.ssp55.superstrategyservice.trading.adapter.out.persistence;

import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.StrategyStreamStateEntity;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataStrategyStreamStateRepository;
import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * PostgreSQL/JPA-реализация {@link StrategyStateStore} для окна свечей и EMA по ключу {@code runId + ticker}.
 */
public class JpaStrategyStateStore implements StrategyStateStore {

    private final SpringDataStrategyStreamStateRepository repository;
    private final JsonMapper jsonMapper;
    private final JavaType closesListType;
    private final Clock clock;

    public JpaStrategyStateStore(
            SpringDataStrategyStreamStateRepository repository,
            JsonMapper jsonMapper,
            Clock clock
    ) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper must not be null");
        this.closesListType = jsonMapper.getTypeFactory().constructCollectionType(List.class, String.class);
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public Optional<StreamIndicatorState> findByStreamKey(CandleStreamKey key) {
        Objects.requireNonNull(key, "key must not be null");
        return repository.findByRunIdAndTicker(key.runId(), key.ticker())
                .map(this::toDomain);
    }

    @Override
    public List<StreamIndicatorState> findAll() {
        return repository.findAll().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void save(StreamIndicatorState state) {
        Objects.requireNonNull(state, "state must not be null");
        CandleStreamKey key = state.streamKey();
        StrategyStreamStateEntity entity = repository.findByRunIdAndTicker(key.runId(), key.ticker())
                .orElseGet(() -> new StrategyStreamStateEntity(key.runId(), key.ticker()));

        List<String> rawCloses = state.recentCloses().stream()
                .map(BigDecimal::toPlainString)
                .toList();
        String closesJson = jsonMapper.writeValueAsString(rawCloses);

        entity.updateState(
                state.tradingDate(),
                state.lastSequenceNumber(),
                closesJson,
                state.fastEma(),
                state.slowEma(),
                state.prevFastEma(),
                state.prevSlowEma(),
                clock.instant()
        );
        repository.saveAndFlush(entity);
    }

    private StreamIndicatorState toDomain(StrategyStreamStateEntity entity) {
        List<String> rawCloses = entity.getRecentClosesJson() == null || entity.getRecentClosesJson().isBlank()
                ? List.of()
                : jsonMapper.readValue(entity.getRecentClosesJson(), closesListType);
        List<BigDecimal> closes = rawCloses.stream()
                .map(BigDecimal::new)
                .toList();
        return new StreamIndicatorState(
                new CandleStreamKey(entity.getRunId(), entity.getTicker()),
                entity.getTradingDate(),
                entity.getLastSequenceNumber(),
                closes,
                entity.getFastEma(),
                entity.getSlowEma(),
                entity.getPrevFastEma(),
                entity.getPrevSlowEma()
        );
    }
}
