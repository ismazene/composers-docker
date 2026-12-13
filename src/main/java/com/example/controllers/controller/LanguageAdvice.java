package com.example.controllers.controller;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.example.controllers.domain.Language;

@ControllerAdvice
public class LanguageAdvice {

    @ModelAttribute("currentLanguage")
    public Language currentLanguage() {
        return Language.current();
    }

    @ModelAttribute("languages")
    public Language[] languages() {
        return Language.values();
    }
}
