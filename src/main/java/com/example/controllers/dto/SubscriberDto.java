package com.example.controllers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubscriberDto(
        @NotBlank(message = "{valid.username.required}")
        @Size(max = 50, message = "{valid.max50}")
        String username,

        @NotBlank(message = "{valid.email.required}")
        @Email(message = "{valid.email.invalid}")
        @Size(max = 100, message = "{valid.max100}")
        String email) {

    public static SubscriberDto empty() {
        return new SubscriberDto(null, null);
    }
}
