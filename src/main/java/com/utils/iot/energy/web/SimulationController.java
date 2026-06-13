package com.utils.iot.energy.web;

import com.utils.iot.energy.service.SimulationService;
import com.utils.iot.energy.web.dto.SimulationStateDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for inspecting and controlling the simulation.
 */
@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    @GetMapping("/state")
    public SimulationStateDto state() {
        return service.getState();
    }

    @PostMapping("/start")
    public SimulationStateDto start() {
        service.start();
        return service.getState();
    }

    @PostMapping("/pause")
    public SimulationStateDto pause() {
        service.pause();
        return service.getState();
    }

    @PostMapping("/reset")
    public SimulationStateDto reset() {
        service.reset();
        return service.getState();
    }
}
