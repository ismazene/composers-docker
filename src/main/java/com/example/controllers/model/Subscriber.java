package com.example.controllers.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Usuario suscrito a un compositor. El token (primer campo) sirve de clave y va en el enlace para darse de baja. */
public class Subscriber {
    private String token;
    private String composerStageName;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(max = 50, message = "Máximo 50 caracteres")
    private String username;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no es válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String email;

    public Subscriber() { }

    public Subscriber(String[] f) {
        this.token = Composer.field(f, 0);
        this.composerStageName = Composer.field(f, 1);
        this.username = Composer.field(f, 2);
        this.email = Composer.field(f, 3);
    }

    public static final String CSV_HEADER = "token,composerStageName,username,email";

    public String toCsv() {
        return Csv.toLine(new String[] { token, composerStageName, username, email });
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getComposerStageName() { return composerStageName; }
    public void setComposerStageName(String composerStageName) { this.composerStageName = composerStageName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
