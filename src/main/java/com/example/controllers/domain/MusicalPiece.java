package com.example.controllers.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import com.example.controllers.util.Csv;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(of = "id")
public class MusicalPiece {
    private int id;

    @NotBlank(message = "{valid.title.required}")
    @Size(max = 150, message = "{valid.max150}")
    private String title;

    private String composerStageName;

    @PastOrPresent(message = "{valid.premiere.past}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate premiere;

    @NotNull(message = "{valid.instrumentation.required}")
    private Instrumentation instrumentation;

    private List<@Size(max = 150, message = "{valid.alternativeTitle}") String> alternativeTitles = new ArrayList<>();

    @Pattern(regexp = "https?://\\S+", message = "{valid.url}")
    private String link;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate registrationDate;

    private Language addedInLanguage;

    public MusicalPiece() {
        this.registrationDate = LocalDate.now();
    }

    public static final String CSV_HEADER = "id,title,composerStageName,premiere,instrumentation,alternativeTitles,link,registrationDate,addedInLanguage";

    public static MusicalPiece fromCsv(String[] f) {
        MusicalPiece p = new MusicalPiece();
        p.setId(Integer.parseInt(f[0]));
        p.setTitle(Csv.field(f, 1));
        p.setComposerStageName(Csv.field(f, 2));
        p.setPremiere(Csv.date(Csv.field(f, 3)));
        p.setInstrumentation(instrumentation(Csv.field(f, 4)));
        p.setAlternativeTitles(Csv.field(f, 5) == null ? List.of() : List.of(Csv.field(f, 5).split("\\|")));
        p.setLink(Csv.field(f, 6));
        p.setRegistrationDate(Csv.date(Csv.field(f, 7)));
        p.setAddedInLanguage(Language.parse(Csv.field(f, 8)));
        return p;
    }

    public String[] toCsv() {
        return new String[] { String.valueOf(id), title, composerStageName, Csv.str(premiere), Csv.str(instrumentation),
                alternativeTitles.isEmpty() ? null : String.join("|", alternativeTitles), link, Csv.str(registrationDate),
                Csv.str(addedInLanguage) };
    }

    private static Instrumentation instrumentation(String s) {
        try {
            return s == null ? Instrumentation.OTHER : Instrumentation.valueOf(s);
        } catch (IllegalArgumentException e) {
            return Instrumentation.OTHER;
        }
    }

    @AssertTrue(message = "{valid.premiere.year}")
    public boolean isPremierePlausible() {
        return premiere == null || premiere.getYear() >= 1000;
    }

    public void setAlternativeTitles(List<String> titles) {
        this.alternativeTitles = titles == null ? new ArrayList<>()
                : new ArrayList<>(titles.stream().filter(t -> t != null && !t.isBlank()).map(String::trim).toList());
    }
}
