package com.lumina.dbui;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@SpringBootApplication
@OpenAPIDefinition(
        info = @Info(
                title = "Sybase Database Query API",
                version = "1.0",
                description = "Spring Boot application for executing SQL queries against Sybase database"
        )
)
public class LuminaDbUiApplication {
    public static void main(String[] args) {
        SpringApplication.run(LuminaDbUiApplication.class, args);
    }
}
