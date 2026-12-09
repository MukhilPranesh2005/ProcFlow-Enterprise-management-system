package com.enterprise.procurement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Main entry point for Enterprise Procurement System.
 * Module 1: Procurement Master Data Management
 */
@SpringBootApplication
@EnableJpaAuditing
public class EnterpriseProcurementApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnterpriseProcurementApplication.class, args);
    }
}
