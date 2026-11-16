package com.beans.blueprints;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan,
 * so every class in com.beans.blueprints.* with a stereotype annotation is picked up automatically.
 */
@SpringBootApplication
public class BlueprintLibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlueprintLibraryApplication.class, args);
    }
}
