package com.fintech.ledgerflow.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HelloService {

    @Value("${spring.application.name}")
    private String appName;

    public String greeting() {
        return "Hello from " + appName;
    }
}
