package com.example.controllers.domain;

import java.time.LocalDate;

import com.example.controllers.util.Csv;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "token")
public class Subscriber {
    private String token;
    private String composerStageName;
    private String username;
    private String email;
    private LocalDate subscriptionDate;

    public static final String CSV_HEADER = "token,composerStageName,username,email,subscriptionDate";

    public static Subscriber fromCsv(String[] f) {
        return new Subscriber(Csv.field(f, 0), Csv.field(f, 1), Csv.field(f, 2), Csv.field(f, 3), Csv.date(Csv.field(f, 4)));
    }

    public String[] toCsv() {
        return new String[] { token, composerStageName, username, email, Csv.str(subscriptionDate) };
    }
}
