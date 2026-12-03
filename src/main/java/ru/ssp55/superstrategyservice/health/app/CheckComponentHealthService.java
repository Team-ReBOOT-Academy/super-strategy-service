package ru.ssp55.superstrategyservice.health.app;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Проверяет состояние всех классов, реализующих ServiceComponent
 */
@Service
public class CheckComponentHealthService {
    private List<ServiceComponent> components;


}
