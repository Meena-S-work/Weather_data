package com.weather.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Weather Data Management System API")
                        .version("1.0.0")
                        .description("Comprehensive REST API for managing weather data with advanced filtering, " +
                                "sorting, and statistical analysis capabilities. This API provides endpoints to " +
                                "process CSV weather files, store data in database, and retrieve analyzed weather information.")
                        .contact(new Contact()
                                .name("Development Team")
                                .email("dev@weather.example.com")
                                .url("https://weather.example.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Development Server"),
                        new Server()
                                .url("https://api.weather.example.com")
                                .description("Production Server"),
                        new Server()
                                .url("https://staging-api.weather.example.com")
                                .description("Staging Server")
                ));
    }
}
