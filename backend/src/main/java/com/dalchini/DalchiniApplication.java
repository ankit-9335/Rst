package com.dalchini;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DalchiniApplication {

    public static void main(String[] args) {
        SpringApplication.run(DalchiniApplication.class, args);
    }

}
