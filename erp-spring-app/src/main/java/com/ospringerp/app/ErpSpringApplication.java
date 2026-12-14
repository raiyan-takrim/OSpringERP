package com.ospringerp.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Runtime 1: Spring Boot. Component scanning covers every module's
 * {@code com.ospringerp.<module>.spring} package, so their @Configuration and menus load automatically.
 */
@SpringBootApplication(scanBasePackages = "com.ospringerp")
public class ErpSpringApplication {

    public static void main(String[] args) {
        SpringApplication.run(ErpSpringApplication.class, args);
    }
}
