package com.chatura.invoicechecker;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class InvoiceCheckerApplication {
    public static void main(String[] args) {
        SpringApplication.run(InvoiceCheckerApplication.class, args);
    }

    /** Injected instead of calling LocalDate.now() directly, so tests can fix "today". */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
