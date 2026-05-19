package com.pradeep.fraudengine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class VolteFraudEngineApplication {
    public static void main(String[] args) {
        SpringApplication.run(VolteFraudEngineApplication.class, args);
    }
}
