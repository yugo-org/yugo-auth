package com.yugo.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode;

@SpringBootApplication
@EnableSpringDataWebSupport(pageSerializationMode = PageSerializationMode.VIA_DTO)
@ComponentScan(basePackages = {
        "com.yugo.auth",
        "com.yugo.common" // Scans commons package
})
public class YugoAuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(YugoAuthApplication.class, args);
    }
}
