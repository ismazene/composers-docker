package com.example.controllers.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import lombok.Getter;
import lombok.Setter;

@Configuration
@Getter
@Setter
@PropertySource(value = "classpath:/config/email.properties", encoding = "UTF-8")
public class EmailConfig {
    @Value("${email.subject}")
    private String subject;
    @Value("${email.greeting}")
    private String greeting;
    @Value("${email.body}")
    private String body;
    @Value("${email.profileLink}")
    private String profileLink;
    @Value("${email.newImage}")
    private String newImage;
    @Value("${email.unsubscribe}")
    private String unsubscribe;
    @Value("${email.unsubscribeLink}")
    private String unsubscribeLink;
}
