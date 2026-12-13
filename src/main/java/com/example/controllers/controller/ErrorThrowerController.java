package com.example.controllers.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.controllers.exception.CustomException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
public class ErrorThrowerController {

    @GetMapping("/errorThrower")
    public String errorThrowerController(@RequestParam(required = false) String param) {
        log.info("GET /errorThrower");
        if (true) throw new RuntimeException("I'm throwing an error");
        return "indexView";
    }

    @GetMapping("/customErrorThrower")
    public String customErrorThrowerController(@RequestParam(required = false) String param) throws CustomException {
        log.info("GET /customErrorThrower");
        if (true) throw new CustomException("I'm throwing a custom error");
        return "indexView";
    }
}
