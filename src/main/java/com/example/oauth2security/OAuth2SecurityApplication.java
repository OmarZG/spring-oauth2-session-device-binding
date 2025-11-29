package com.example.oauth2security;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OAuth2SecurityApplication {

    public static void main(String[] args) {
        SpringApplication.run(OAuth2SecurityApplication.class, args);
    }
}
