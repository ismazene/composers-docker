package com.example.controllers.dto;

public record SearchDto(String text) {

    public static SearchDto empty() {
        return new SearchDto(null);
    }
}
