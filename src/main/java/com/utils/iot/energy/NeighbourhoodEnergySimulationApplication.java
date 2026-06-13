package com.utils.iot.energy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NeighbourhoodEnergySimulationApplication {

    public static void main(String[] args) {
        SpringApplication.run(NeighbourhoodEnergySimulationApplication.class, args);
    }

}
