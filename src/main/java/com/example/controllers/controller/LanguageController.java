package com.example.controllers.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.servlet.LocaleResolver;

import com.example.controllers.domain.Language;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
public class LanguageController {
    private final LocaleResolver localeResolver;

    public LanguageController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @GetMapping("/lang/{language}")
    public String changeLanguage(@PathVariable Language language, @RequestHeader(value = "Referer", required = false) String referer,
            HttpServletRequest request, HttpServletResponse response) {
        log.info("GET /lang/{}", language);
        localeResolver.setLocale(request, response, language.getLocale());
        String host = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort() + "/";
        return "redirect:" + (referer != null && referer.startsWith(host) ? referer.substring(host.length() - 1) : "/");
    }
}
