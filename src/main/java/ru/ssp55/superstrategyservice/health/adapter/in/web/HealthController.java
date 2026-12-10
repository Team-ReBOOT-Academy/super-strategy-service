package ru.ssp55.superstrategyservice.health.adapter.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ssp55.superstrategyservice.health.port.in.CheckHealthUseCase;

@RestController
@RequestMapping("/health")
@RequiredArgsConstructor
public class HealthController {

    private final CheckHealthUseCase checkHealthUseCase;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<HealthResponseDto> getHealth() {
        return ResponseEntity.ok(HealthResponseDto.from(checkHealthUseCase.checkHealth()));
    }
}
