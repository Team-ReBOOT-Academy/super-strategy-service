package ru.ssp55.superstrategyservice.trading.adapter.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ssp55.superstrategyservice.trading.domain.model.ActiveStrategyStatus;
import ru.ssp55.superstrategyservice.trading.domain.model.StrategyType;
import ru.ssp55.superstrategyservice.trading.port.in.ManageActiveStrategyUseCase;

import java.util.Arrays;
import java.util.List;

/**
 * HTTP-эндпоинт для просмотра и переключения активной торговой стратегии на работающем сервисе.
 */
@RestController
@RequestMapping("/api/strategy")
@RequiredArgsConstructor
public class StrategyController {

    private final ManageActiveStrategyUseCase manageActiveStrategyUseCase;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ActiveStrategyStatus> getActiveStrategy() {
        return ResponseEntity.ok(manageActiveStrategyUseCase.getActiveStrategy());
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> switchStrategy(@RequestBody(required = false) SwitchStrategyRequest request) {
        String rawType = request == null ? null : request.strategy();
        try {
            StrategyType nextType = StrategyType.fromString(rawType);
            return ResponseEntity.ok(manageActiveStrategyUseCase.switchStrategy(nextType));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    new StrategyErrorResponse(e.getMessage(), Arrays.asList(StrategyType.values()))
            );
        }
    }

    public record SwitchStrategyRequest(String strategy) {
    }

    public record StrategyErrorResponse(String error, List<StrategyType> availableStrategies) {
    }
}
