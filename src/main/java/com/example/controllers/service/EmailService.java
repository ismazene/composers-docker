package com.example.controllers.service;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.controllers.model.Composer;
import com.example.controllers.model.Subscriber;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/** Envia los correos a los suscriptores cuando se modifica un compositor. */
@Service
public class EmailService {
    // JavaMailSender es la interfaz de Spring para enviar correos. Spring Boot crea el bean solo
    // con los datos spring.mail.* del application.properties (servidor, puerto, usuario...)
    private final JavaMailSender sender;
    private final String from;
    private final String baseUrl;

    public EmailService(JavaMailSender sender, @Value("${app.mail-from}") String from, @Value("${app.base-url}") String baseUrl) {
        this.sender = sender;
        this.from = from;
        this.baseUrl = baseUrl;
    }

    /**
     * @Async: se ejecuta en otro hilo y el controlador no espera a que termine (por eso devuelve void).
     * image es null si en la edicion no se ha subido una imagen nueva.
     */
    @Async
    public void sendComposerUpdated(Subscriber s, Composer c, Path image) {
        try {
            // MimeMessage (Jakarta Mail) es un correo en formato MIME: puede tener varias partes (html, imagenes, adjuntos)
            MimeMessage message = sender.createMimeMessage();
            // MimeMessageHelper (Spring) ayuda a rellenar el MimeMessage. El true es para que sea multipart
            // (hace falta para meter la imagen) y "UTF-8" para que salgan bien las tildes
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(s.getEmail());
            helper.setSubject("Novedades de " + c.getStageName());

            String unsubscribe = UriComponentsBuilder.fromUriString(baseUrl).path("/unsubscribe/{t}").buildAndExpand(s.getToken()).toUriString();
            String profile = UriComponentsBuilder.fromUriString(baseUrl).path("/composer/{n}").buildAndExpand(c.getStageName()).encode().toUriString();
            String html = "<h2>Hola " + HtmlUtils.htmlEscape(s.getUsername()) + "</h2>"
                    + "<p>Se ha actualizado el perfil de <b>" + HtmlUtils.htmlEscape(c.getStageName()) + "</b>.</p>"
                    + "<p><a href='" + profile + "'>Ver el perfil</a></p>"
                    + (image != null ? "<p>Nueva imagen:</p><img src='cid:imagen' style='max-width:300px'>" : "")
                    + "<hr><p style='font-size:small'>Si no quieres recibir más correos: <a href='" + unsubscribe
                    + "'>anular la suscripción</a></p>";
            // El segundo parametro true indica que el texto es HTML
            helper.setText(html, true);
            // addInline mete la imagen dentro del correo; en el html se usa con src='cid:imagen'.
            // Se añade despues de setText (si no, algunos clientes no la enlazan)
            if (image != null) helper.addInline("imagen", new FileSystemResource(image));
            sender.send(message);
        } catch (MessagingException | MailException e) {
            // MessagingException (Jakarta Mail) salta si el mensaje esta mal formado;
            // MailException (Spring) si falla el envio (servidor caido, usuario incorrecto...).
            // Como es asincrono no se puede avisar al usuario, solo dejarlo en el log
            System.err.println("No se ha podido enviar el correo a " + s.getEmail() + ": " + e.getMessage());
        }
    }
}
