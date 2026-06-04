package com.prm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PrmApplication {

    public static void main(String[] arguments) {
        SpringApplication.run(PrmApplication.class, arguments);
    }
}
