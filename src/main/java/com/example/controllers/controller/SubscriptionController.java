package com.example.controllers.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.controllers.config.MessagesConfig;
import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Subscriber;
import com.example.controllers.dto.SubscriberDto;
import com.example.controllers.exception.DuplicateSubscriberException;
import com.example.controllers.service.ComposerService;
import com.example.controllers.service.SubscriberService;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
public class SubscriptionController {
    private final ComposerService composerService;
    private final SubscriberService subscriberService;
    private final MessagesConfig messages;

    public SubscriptionController(ComposerService composerService, SubscriberService subscriberService, MessagesConfig messages) {
        this.composerService = composerService;
        this.subscriberService = subscriberService;
        this.messages = messages;
    }

    @GetMapping("/composer/{stageName}/subscribe")
    public String subscribeForm(@PathVariable String stageName, Model model) {
        log.info("GET /composer/{}/subscribe", stageName);
        model.addAttribute("composer", composerService.getComposer(stageName));
        model.addAttribute("subscriber", SubscriberDto.empty());
        return "suscribirseAlCompositorView";
    }

    @PostMapping("/composer/{stageName}/subscribe")
    public String subscribe(@PathVariable String stageName, @Valid @ModelAttribute("subscriber") SubscriberDto dto,
            BindingResult result, Model model, RedirectAttributes ra) {
        log.info("POST /composer/{}/subscribe", stageName);
        Composer c = composerService.getComposer(stageName);
        if (!result.hasErrors()) {
            try {
                subscriberService.subscribe(c.getStageName(), dto);
                ra.addFlashAttribute("message", messages.get("welcome.subscription", c.getStageName()));
                return "redirect:" + UriComponentsBuilder.fromPath("/composer/{n}").buildAndExpand(c.getStageName()).encode().toUriString();
            } catch (DuplicateSubscriberException ex) {
                log.error("Suscripción repetida: {}", ex.getMessage());
                result.rejectValue("email", "duplicate", ex.getMessage());
            }
        }
        model.addAttribute("composer", c);
        return "suscribirseAlCompositorView";
    }

    @GetMapping("/unsubscribe/{token}")
    public String unsubscribeForm(@PathVariable String token, Model model) {
        log.info("GET /unsubscribe/{}", token);
        model.addAttribute("subscriber", subscriberService.getByToken(token));
        return "anularSuscripcionAlCompositorView";
    }

    @PostMapping("/unsubscribe/{token}")
    public String unsubscribe(@PathVariable String token, RedirectAttributes ra) {
        log.info("POST /unsubscribe/{}", token);
        Subscriber s = subscriberService.unsubscribe(token);
        ra.addFlashAttribute("message", messages.get("ok.unsubscribed", s.getEmail(), s.getComposerStageName()));
        return "redirect:/";
    }
}
