package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.port.in.ReceiveMarketCandleUseCase;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

/**
 * Kafka-потребитель закрытых свечей {@code market.candle.closed} из темы {@code CANDLE_TOPIC}.
 * Использует уникальный {@code groupId} студента и ручное подтверждение оффсетов.
 */
@Slf4j
@Component
@ConditionalOnKafkaEnabled
public class CandleKafkaListener {

    private final JsonMapper jsonMapper;
    private final JavaType envelopeType;
    private final MarketCandleMapper mapper;
    private final ReceiveMarketCandleUseCase receiveMarketCandleUseCase;

    public CandleKafkaListener(
            JsonMapper jsonMapper,
            MarketCandleMapper mapper,
            ReceiveMarketCandleUseCase receiveMarketCandleUseCase
    ) {
        this.jsonMapper = jsonMapper;
        this.envelopeType = jsonMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, CandleClosedPayloadDto.class);
        this.mapper = mapper;
        this.receiveMarketCandleUseCase = receiveMarketCandleUseCase;
    }

    @KafkaListener(
            id = "market-candle-listener",
            idIsGroup = false,
            groupId = "${app.kafka.group-id}",
            topics = "${app.kafka.topics.candles}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        try {
            EventEnvelope<CandleClosedPayloadDto> envelope =
                    jsonMapper.readValue(record.value(), envelopeType);
            MarketCandle candle = mapper.toDomain(envelope);
            receiveMarketCandleUseCase.handle(candle);
        } catch (Exception e) {
            log.atWarn()
                    .addKeyValue("topic", record.topic())
                    .addKeyValue("partition", record.partition())
                    .addKeyValue("offset", record.offset())
                    .addKeyValue("errorType", e.getClass().getSimpleName())
                    .addKeyValue("reason", e.getMessage())
                    .log("Failed to process closed market candle message");
        } finally {
            acknowledgment.acknowledge();
        }
    }
}
