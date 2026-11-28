package com.fintech.ledgerflow.controller;

import com.fintech.ledgerflow.dto.ApiResponse;
import com.fintech.ledgerflow.service.HelloService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sample controller - delete or replace once you add real features. */
@RestController
@RequestMapping("/api/v1/hello")
public class HelloController {

    private final HelloService helloService;

    public HelloController(HelloService helloService) {
        this.helloService = helloService;
    }

    @GetMapping
    public ApiResponse<String> hello() {
        return ApiResponse.ok(helloService.greeting());
    }
}
