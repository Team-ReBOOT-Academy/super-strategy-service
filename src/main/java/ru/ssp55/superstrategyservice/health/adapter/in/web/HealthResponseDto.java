package ru.ssp55.superstrategyservice.health.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentStatus;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceStatus;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HTTP DTO ответа эндпоинта {@code GET /health}. Правила сериализации JSON изолированы в слое адаптеров.
 */
public record HealthResponseDto(
        ServiceStatus status,
        String service,
        String version,
        Map<String, ComponentHealthDto> components
) {

    public static HealthResponseDto from(ServiceHealth health) {
        Map<String, ComponentHealthDto> mapped = new LinkedHashMap<>();
        health.components().forEach((name, componentHealth) ->
                mapped.put(name, ComponentHealthDto.from(componentHealth))
        );
        return new HealthResponseDto(
                health.status(),
                health.service(),
                health.version(),
                Collections.unmodifiableMap(mapped)
        );
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ComponentHealthDto(
            ServiceComponentStatus status,
            String details
    ) {
        static ComponentHealthDto from(ServiceComponentHealth health) {
            return new ComponentHealthDto(health.status(), health.details());
        }
    }
}
