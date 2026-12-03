package ru.ssp55.superstrategyservice.health.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ssp55.superstrategyservice.health.app.CheckComponentHealthService;
import ru.ssp55.superstrategyservice.health.core.ServiceHealth;

@RestController
@RequestMapping("/health")
@RequiredArgsConstructor
public class HealthController {

    private final CheckComponentHealthService checkComponentHealthService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ServiceHealth> getHealth() {
        return ResponseEntity.ok(checkComponentHealthService.checkHealth());
    }
}
