package com.yugo.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class YugoAuthApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(YugoAuthApplication.class);
        application.addInitializers(new DotenvInitializer());
        application.run(args);
    }
}