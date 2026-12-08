package com.spms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of the Smart Parking Management System (SPMS).
 *
 * <p>{@code @SpringBootApplication} enables component scanning of the {@code com.spms}
 * package tree, so every {@code @Service}, {@code @Component} and {@code @Controller}
 * is registered as a singleton-scoped bean in one ApplicationContext.
 * {@code @EnableScheduling} activates {@code ReservationExpiryScheduler}, which models
 * "time" as an actor (expiry of holds, no-shows and 15-minute end-of-booking alerts).</p>
 */
@SpringBootApplication
@EnableScheduling
public class SpmsApplication {

    public static void main(String[] args) {
        // Starts the embedded web server, creates the singleton beans and seeds demo data.
        SpringApplication.run(SpmsApplication.class, args);
    }
}
