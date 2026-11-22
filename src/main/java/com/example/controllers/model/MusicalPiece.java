package com.example.controllers.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Obra musical. Pertenece a un compositor a través de su nombre artístico. */
public class MusicalPiece implements Serializable {
    private int id; // lo asigna el servicio; identifica la obra al editarla

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    private String title;

    // Se valida en el controlador (puede venir de la lista o ser un compositor nuevo)
    private String composerStageName;

    @PastOrPresent(message = "El estreno no puede estar en el futuro")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate premiere; // opcional

    @NotNull(message = "Elige una instrumentación")
    private Instrumentation instrumentation;

    private List<@Size(max = 150, message = "Cada título alternativo admite 150 caracteres") String> alternativeTitles = new ArrayList<>();

    @Pattern(regexp = "https?://\\S+", message = "Debe ser una URL http(s)")
    private String link;

    public MusicalPiece() { }

    public MusicalPiece(String title, String composerStageName, LocalDate premiere, Instrumentation instrumentation,
            List<String> alternativeTitles, String link) {
        this.title = title;
        this.composerStageName = composerStageName;
        this.premiere = premiere;
        this.instrumentation = instrumentation;
        setAlternativeTitles(alternativeTitles);
        this.link = link;
    }

    /** Constructor a partir de los campos de una linea del csv. Los titulos alternativos van separados por | */
    public MusicalPiece(String[] f) {
        this(Composer.field(f, 1), Composer.field(f, 2), Composer.date(Composer.field(f, 3)),
                instrumentation(Composer.field(f, 4)),
                Composer.field(f, 5) == null ? List.of() : List.of(Composer.field(f, 5).split("\\|")), Composer.field(f, 6));
        this.id = Integer.parseInt(f[0]);
    }

    public static final String CSV_HEADER = "id,title,composerStageName,premiere,instrumentation,alternativeTitles,link";

    public String toCsv() {
        return Csv.toLine(new String[] { String.valueOf(id), title, composerStageName, Composer.str(premiere),
                Composer.str(instrumentation), alternativeTitles.isEmpty() ? null : String.join("|", alternativeTitles), link });
    }

    private static Instrumentation instrumentation(String s) {
        try {
            return s == null ? Instrumentation.OTHER : Instrumentation.valueOf(s);
        } catch (IllegalArgumentException e) {
            return Instrumentation.OTHER;
        }
    }

    @AssertTrue(message = "El estreno debe ser posterior al año 1000")
    public boolean isPremierePlausible() {
        return premiere == null || premiere.getYear() >= 1000;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getComposerStageName() { return composerStageName; }
    public void setComposerStageName(String composerStageName) { this.composerStageName = composerStageName; }
    public LocalDate getPremiere() { return premiere; }
    public void setPremiere(LocalDate premiere) { this.premiere = premiere; }
    public Instrumentation getInstrumentation() { return instrumentation; }
    public void setInstrumentation(Instrumentation instrumentation) { this.instrumentation = instrumentation; }
    public List<String> getAlternativeTitles() { return alternativeTitles; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    /** Descarta entradas vacías ("a,,b") y espacios sobrantes. */
    public void setAlternativeTitles(List<String> titles) {
        this.alternativeTitles = titles == null ? new ArrayList<>()
                : new ArrayList<>(titles.stream().filter(t -> t != null && !t.isBlank()).map(String::trim).toList());
    }
}
