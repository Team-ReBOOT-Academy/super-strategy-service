package ru.ssp55.superstrategyservice.trading.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.ssp55.superstrategyservice.trading.domain.model.ActiveStrategyStatus;
import ru.ssp55.superstrategyservice.trading.domain.model.StrategyType;
import ru.ssp55.superstrategyservice.trading.port.in.ManageActiveStrategyUseCase;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StrategyController.class)
class StrategyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ManageActiveStrategyUseCase switchableTradingStrategy;

    @Test
    void returnsCurrentStrategyStatus() throws Exception {
        when(switchableTradingStrategy.getActiveStrategy()).thenReturn(
                new ActiveStrategyStatus(StrategyType.EMA_CROSSOVER, List.of(StrategyType.values()))
        );

        mockMvc.perform(get("/api/strategy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStrategy").value("EMA_CROSSOVER"))
                .andExpect(jsonPath("$.availableStrategies[2]").value("ALTERNATING"));
    }

    @Test
    void switchesStrategyWithoutRestart() throws Exception {
        when(switchableTradingStrategy.switchStrategy(StrategyType.ALTERNATING)).thenReturn(
                new ActiveStrategyStatus(StrategyType.ALTERNATING, List.of(StrategyType.values()))
        );

        mockMvc.perform(put("/api/strategy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"strategy\":\"alternating\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStrategy").value("ALTERNATING"));
    }

    @Test
    void returnsBadRequestForUnknownStrategy() throws Exception {
        mockMvc.perform(put("/api/strategy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"strategy\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.availableStrategies").isArray());
    }
}
