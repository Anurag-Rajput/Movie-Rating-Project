package com.javabrains.ratings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class RatingsDataApplication {
    public static void main(String[] args) {
        SpringApplication.run(RatingsDataApplication.class, args);
    }
}
