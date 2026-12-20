package com.example.forum;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ForumServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ForumServerApplication.class, args);
    }
}
