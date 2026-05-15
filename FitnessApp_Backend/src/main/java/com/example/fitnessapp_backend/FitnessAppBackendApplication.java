package com.example.fitnessapp_backend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.fitnessapp_backend.mapper")
public class FitnessAppBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(FitnessAppBackendApplication.class, args);
    }

}