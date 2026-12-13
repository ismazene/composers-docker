package com.example.controllers.domain;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

import com.example.controllers.util.Csv;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(of = "stageName")
public class Composer {
    private String stageName;
    private String name;
    private Map<Language, String> biographies = new EnumMap<>(Language.class);
    private LocalDate birthDate;
    private LocalDate deathDate;
    private String nationality;
    private String birthPlace;
    private String deathPlace;
    private String photo;
    private String image;
    private LocalDate registrationDate;
    private Integer createdInVersion;
    private Language addedInLanguage;

    public static final String CSV_HEADER = "stageName,name,biography,birthDate,deathDate,nationality,birthPlace,deathPlace,photo,image,registrationDate,createdInVersion,addedInLanguage,biographyVa";

    public static Composer fromCsv(String[] f) {
        Composer c = new Composer();
        c.setStageName(Csv.field(f, 0));
        c.setName(Csv.field(f, 1));
        c.setBiography(Language.ES, Csv.field(f, 2));
        c.setBirthDate(Csv.date(Csv.field(f, 3)));
        c.setDeathDate(Csv.date(Csv.field(f, 4)));
        c.setNationality(Csv.field(f, 5));
        c.setBirthPlace(Csv.field(f, 6));
        c.setDeathPlace(Csv.field(f, 7));
        c.setPhoto(Csv.field(f, 8));
        c.setImage(Csv.field(f, 9));
        c.setRegistrationDate(Csv.date(Csv.field(f, 10)));
        String version = Csv.field(f, 11);
        c.setCreatedInVersion(version == null ? null : Integer.valueOf(version));
        c.setAddedInLanguage(Language.parse(Csv.field(f, 12)));
        c.setBiography(Language.VA, Csv.field(f, 13));
        return c;
    }

    public String[] toCsv() {
        return new String[] { stageName, name, getBiography(Language.ES), Csv.str(birthDate), Csv.str(deathDate), nationality,
                birthPlace, deathPlace, photo, image, Csv.str(registrationDate), Csv.str(createdInVersion),
                Csv.str(addedInLanguage), getBiography(Language.VA) };
    }

    public String getBiography(Language language) {
        return biographies.get(language);
    }

    public void setBiography(Language language, String text) {
        if (text == null || text.isBlank()) biographies.remove(language);
        else biographies.put(language, text);
    }

    public String getBiography() {
        String text = getBiography(Language.current());
        return text != null ? text : getBiography(Language.ES);
    }

    public int getLifespan() {
        LocalDate end = deathDate == null ? LocalDate.now() : deathDate;
        return birthDate == null ? 0 : birthDate.until(end).getYears();
    }
}
