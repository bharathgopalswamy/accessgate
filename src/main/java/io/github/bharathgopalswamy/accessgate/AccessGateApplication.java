package io.github.bharathgopalswamy.accessgate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AccessGateApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccessGateApplication.class, args);
    }
}
