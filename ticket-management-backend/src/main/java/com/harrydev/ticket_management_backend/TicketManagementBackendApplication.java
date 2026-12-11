package com.harrydev.ticket_management_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class TicketManagementBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketManagementBackendApplication.class, args);
    }

}
