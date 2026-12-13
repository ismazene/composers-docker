package com.example.controllers.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Language;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ComposerDto(
        @Size(max = 100, message = "{valid.max100}")
        @Pattern(regexp = NO_SLASH, message = "{valid.noSlash}")
        String name,

        @Size(max = 100, message = "{valid.max100}")
        @Pattern(regexp = NO_SLASH, message = "{valid.noSlash}")
        String stageName,

        @Size(max = 2000, message = "{valid.max2000}")
        String biography,

        @Size(max = 2000, message = "{valid.max2000}")
        String biographyVa,

        @NotNull(message = "{valid.birthDate.required}")
        @PastOrPresent(message = "{valid.birthDate.past}")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate birthDate,

        @PastOrPresent(message = "{valid.deathDate.past}")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate deathDate,

        @NotBlank(message = "{valid.nationality.required}")
        @Size(max = 50, message = "{valid.max50}")
        String nationality,

        @NotBlank(message = "{valid.birthPlace.required}")
        @Size(max = 80, message = "{valid.max80}")
        String birthPlace,

        @Size(max = 80, message = "{valid.max80}")
        String deathPlace,

        @Pattern(regexp = "https?://\\S+", message = "{valid.url}")
        String photo) {

    static final String NO_SLASH = "[^/\\\\]*";

    public static ComposerDto empty(String name) {
        return new ComposerDto(name, name, null, null, null, null, null, null, null, null);
    }

    public static ComposerDto from(Composer c) {
        return new ComposerDto(c.getName(), c.getStageName(), c.getBiography(Language.ES), c.getBiography(Language.VA), c.getBirthDate(), c.getDeathDate(),
                c.getNationality(), c.getBirthPlace(), c.getDeathPlace(), c.getPhoto());
    }

    @AssertTrue(message = "{valid.nameGiven}")
    public boolean isNameGiven() {
        return (name != null && !name.isBlank()) || (stageName != null && !stageName.isBlank());
    }

    @AssertTrue(message = "{valid.birthYear}")
    public boolean isBirthYearPlausible() {
        return birthDate == null || birthDate.getYear() >= 500;
    }

    @AssertTrue(message = "{valid.deathAfterBirth}")
    public boolean isDeathAfterBirth() {
        return birthDate == null || deathDate == null || deathDate.isAfter(birthDate);
    }
}
