package com.rrdz.tvtracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**") // Allows all endpoints in your app
                        .allowedOriginPatterns(
                                "http://localhost:4200",
                                "http://127.0.0.1:4200",
                                "http://robspc.tailf1e1a0.ts.net:4200",
                                "https://robspc.tailf1e1a0.ts.net",
                                "http://10.*.*.*:4200",
                                "http://192.168.*.*:4200",
                                "http://172.16.*.*:4200",
                                "http://172.17.*.*:4200",
                                "http://172.18.*.*:4200",
                                "http://172.19.*.*:4200",
                                "http://172.20.*.*:4200",
                                "http://172.21.*.*:4200",
                                "http://172.22.*.*:4200",
                                "http://172.23.*.*:4200",
                                "http://172.24.*.*:4200",
                                "http://172.25.*.*:4200",
                                "http://172.26.*.*:4200",
                                "http://172.27.*.*:4200",
                                "http://172.28.*.*:4200",
                                "http://172.29.*.*:4200",
                                "http://172.30.*.*:4200",
                                "http://172.31.*.*:4200")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // Allowed HTTP methods
                        .allowedHeaders("*"); // Allows all headers
            }
        };
    }
}
