package com.example.controllers.domain;

import java.util.Locale;

import org.springframework.context.i18n.LocaleContextHolder;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum Language {
    ES(Locale.forLanguageTag("es"), "Castellano"),
    VA(Locale.forLanguageTag("va"), "Valencià");

    private final Locale locale;
    private final String name;

    public static Language current() {
        return fromLocale(LocaleContextHolder.getLocale());
    }

    public static Language fromLocale(Locale locale) {
        return locale != null && "va".equals(locale.getLanguage()) ? VA : ES;
    }

    public static Language parse(String s) {
        try {
            return s == null ? ES : valueOf(s);
        } catch (IllegalArgumentException e) {
            return ES;
        }
    }
}
