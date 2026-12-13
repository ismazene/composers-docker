package com.example.controllers.config;

import java.nio.charset.StandardCharsets;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;

import com.example.controllers.domain.Language;

@Configuration
public class I18nConfig {

    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource ms = new ReloadableResourceBundleMessageSource();
        ms.setBasenames("classpath:i18n/mensajes", "classpath:messages");
        ms.setDefaultEncoding(StandardCharsets.UTF_8.name());
        ms.setAlwaysUseMessageFormat(true);
        ms.setFallbackToSystemLocale(false);
        ms.setDefaultLocale(Language.ES.getLocale());
        return ms;
    }

    @Bean
    public LocaleResolver localeResolver() {
        SessionLocaleResolver resolver = new SessionLocaleResolver();
        resolver.setDefaultLocale(Language.ES.getLocale());
        return resolver;
    }
}
