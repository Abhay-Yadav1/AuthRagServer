package com.example.ragauthserver;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.ragauthserver.mapper")
public class RagAuthServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(RagAuthServerApplication.class, args);
    }
}