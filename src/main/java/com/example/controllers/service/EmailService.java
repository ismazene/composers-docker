package com.example.controllers.service;

import java.nio.file.Path;
import java.text.MessageFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.controllers.config.EmailConfig;
import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Subscriber;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;

/** Envia los correos a los suscriptores cuando se modifica un compositor. Los textos salen de email.properties. */
@Slf4j
@Service
public class EmailService {
    // JavaMailSender es la interfaz de Spring para enviar correos. Spring Boot crea el bean solo
    // con los datos spring.mail.* del application.properties (servidor, puerto, usuario...)
    private final JavaMailSender sender;
    private final EmailConfig texts;
    private final String from;
    private final String baseUrl;

    public EmailService(JavaMailSender sender, EmailConfig texts, @Value("${app.mail-from}") String from,
            @Value("${app.base-url}") String baseUrl) {
        this.sender = sender;
        this.texts = texts;
        this.from = from;
        this.baseUrl = baseUrl;
    }

    // {0} = suscriptor, {1} = compositor (escapados para que no se cuele HTML)
    private static String fill(String text, Subscriber s, Composer c) {
        return MessageFormat.format(text.replace("'", "''"), HtmlUtils.htmlEscape(s.getUsername()), HtmlUtils.htmlEscape(c.getStageName()));
    }

    /** Monta el HTML del correo con los textos de email.properties. image es null si no hay imagen nueva. */
    public String buildHtml(Subscriber s, Composer c, boolean withImage) {
        String unsubscribe = UriComponentsBuilder.fromUriString(baseUrl).path("/unsubscribe/{t}").buildAndExpand(s.getToken()).toUriString();
        String profile = UriComponentsBuilder.fromUriString(baseUrl).path("/composer/{n}").buildAndExpand(c.getStageName()).encode().toUriString();
        return "<h2>" + fill(texts.getGreeting(), s, c) + "</h2>"
                + "<p>" + fill(texts.getBody(), s, c) + "</p>"
                + "<p><a href='" + profile + "'>" + texts.getProfileLink() + "</a></p>"
                + (withImage ? "<p>" + texts.getNewImage() + "</p><img src='cid:imagen' style='max-width:300px'>" : "")
                + "<hr><p style='font-size:small'>" + texts.getUnsubscribe() + " <a href='" + unsubscribe + "'>"
                + texts.getUnsubscribeLink() + "</a></p>";
    }

    public String buildSubject(Subscriber s, Composer c) {
        return MessageFormat.format(texts.getSubject().replace("'", "''"), s.getUsername(), c.getStageName());
    }

    /** @Async: se ejecuta en otro hilo y el controlador no espera a que termine (por eso devuelve void). */
    @Async
    public void sendComposerUpdated(Subscriber s, Composer c, Path image) {
        try {
            MimeMessage message = sender.createMimeMessage();
            // true = multipart (hace falta para meter la imagen) y "UTF-8" para las tildes
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(s.getEmail());
            helper.setSubject(buildSubject(s, c));
            helper.setText(buildHtml(s, c, image != null), true);
            // addInline mete la imagen dentro del correo; en el html se usa con src='cid:imagen'
            if (image != null) helper.addInline("imagen", new FileSystemResource(image));
            sender.send(message);
            log.info("Correo enviado a {} por los cambios en {}", s.getEmail(), c.getStageName());
        } catch (MessagingException | MailException e) {
            // Como es asincrono no se puede avisar al usuario, solo dejarlo en el log
            log.error("No se ha podido enviar el correo a {}: {}", s.getEmail(), e.getMessage());
        }
    }
}
