package ru.ssp55.superstrategyservice.health.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceStatus;
import ru.ssp55.superstrategyservice.health.port.in.CheckHealthUseCase;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CheckHealthUseCase checkComponentHealthService;

    @Test
    void returnsUpResponseWithoutNullDetails() throws Exception {
        when(checkComponentHealthService.checkHealth()).thenReturn(new ServiceHealth(
                ServiceStatus.UP,
                "super-strategy-service",
                "1.0.0",
                Map.of("database", ServiceComponentHealth.up())
        ));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("super-strategy-service"))
                .andExpect(jsonPath("$.version").value("1.0.0"))
                .andExpect(jsonPath("$.components.database.status").value("UP"))
                .andExpect(jsonPath("$.components.database.details").doesNotExist());
    }

    @Test
    void returnsDegradedResponseWithHttp200WhenComponentIsDown() throws Exception {
        when(checkComponentHealthService.checkHealth()).thenReturn(new ServiceHealth(
                ServiceStatus.DEGRADED,
                "super-strategy-service",
                "1.0.0",
                Map.of("database", ServiceComponentHealth.down("connection unavailable"))
        ));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("DEGRADED"))
                .andExpect(jsonPath("$.service").value("super-strategy-service"))
                .andExpect(jsonPath("$.version").value("1.0.0"))
                .andExpect(jsonPath("$.components.database.status").value("DOWN"))
                .andExpect(jsonPath("$.components.database.details").value("connection unavailable"));
    }
}
