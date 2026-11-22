package com.example.controllers.model;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Compositor. El nombre artístico (stageName) actúa como clave. */
public class Composer {
    // "/" y "\" romperían la URL /composer/{stageName}
    private static final String NO_SLASH = "[^/\\\\]*";

    @Size(max = 100, message = "Máximo 100 caracteres")
    @Pattern(regexp = NO_SLASH, message = "No puede contener / ni \\")
    private String name; // nombre real

    @Size(max = 100, message = "Máximo 100 caracteres")
    @Pattern(regexp = NO_SLASH, message = "No puede contener / ni \\")
    private String stageName; // nombre artístico (clave)

    @Size(max = 2000, message = "Máximo 2000 caracteres")
    private String biography;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @PastOrPresent(message = "El nacimiento no puede estar en el futuro")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    @PastOrPresent(message = "El fallecimiento no puede estar en el futuro")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate deathDate; // null si sigue vivo

    @NotBlank(message = "La nacionalidad es obligatoria")
    @Size(max = 50, message = "Máximo 50 caracteres")
    private String nationality;

    @NotBlank(message = "El lugar de nacimiento es obligatorio")
    @Size(max = 80, message = "Máximo 80 caracteres")
    private String birthPlace;

    @Size(max = 80, message = "Máximo 80 caracteres")
    private String deathPlace; // null si sigue vivo

    @Pattern(regexp = "https?://\\S+", message = "Debe ser una URL http(s)")
    private String photo; // foto de perfil (una sola)

    private String image; // nombre del fichero subido al servidor (carpeta uploadDir)

    public Composer() { }

    public Composer(String stageName, String name, String biography, LocalDate birthDate, LocalDate deathDate,
            String nationality, String birthPlace, String deathPlace, String photo) {
        this.stageName = stageName;
        this.name = name;
        this.biography = biography;
        this.birthDate = birthDate;
        this.deathDate = deathDate;
        this.nationality = nationality;
        this.birthPlace = birthPlace;
        this.deathPlace = deathPlace;
        this.photo = photo;
    }

    /** Constructor a partir de los campos de una linea del csv (en el mismo orden que toCsv). */
    public Composer(String[] f) {
        this(field(f, 0), field(f, 1), field(f, 2), date(field(f, 3)), date(field(f, 4)), field(f, 5), field(f, 6),
                field(f, 7), field(f, 8));
        this.image = field(f, 9);
    }

    public static final String CSV_HEADER = "stageName,name,biography,birthDate,deathDate,nationality,birthPlace,deathPlace,photo,image";

    public String toCsv() {
        return Csv.toLine(new String[] { stageName, name, biography, str(birthDate), str(deathDate), nationality,
                birthPlace, deathPlace, photo, image });
    }

    // Las filas antiguas tienen menos columnas: lo que falta es null
    static String field(String[] f, int i) {
        return i < f.length ? f[i] : null;
    }

    // Una fecha vacia o que no se puede leer se trata como null
    static LocalDate date(String s) {
        try {
            return s == null ? null : LocalDate.parse(s);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static String str(Object o) {
        return o == null ? null : o.toString();
    }

    /** Si falta uno de los dos nombres se copia el otro. Llamar solo tras validar. */
    public void normalizeNames() {
        if (stageName == null) stageName = name;
        if (name == null) name = stageName;
    }

    @AssertTrue(message = "Indica el nombre real o el artístico (al menos uno)")
    public boolean isNameGiven() {
        return (name != null && !name.isBlank()) || (stageName != null && !stageName.isBlank());
    }

    @AssertTrue(message = "El nacimiento debe ser posterior al año 500")
    public boolean isBirthYearPlausible() {
        return birthDate == null || birthDate.getYear() >= 500;
    }

    @AssertTrue(message = "El fallecimiento debe ser posterior al nacimiento")
    public boolean isDeathAfterBirth() {
        return birthDate == null || deathDate == null || deathDate.isAfter(birthDate);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStageName() { return stageName; }
    public void setStageName(String stageName) { this.stageName = stageName; }
    public String getBiography() { return biography; }
    public void setBiography(String biography) { this.biography = biography; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public LocalDate getDeathDate() { return deathDate; }
    public void setDeathDate(LocalDate deathDate) { this.deathDate = deathDate; }
    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }
    public String getBirthPlace() { return birthPlace; }
    public void setBirthPlace(String birthPlace) { this.birthPlace = birthPlace; }
    public String getDeathPlace() { return deathPlace; }
    public void setDeathPlace(String deathPlace) { this.deathPlace = deathPlace; }
    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
}
