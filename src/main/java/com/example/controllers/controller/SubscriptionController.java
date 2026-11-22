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

import com.example.controllers.exception.DuplicateSubscriberException;
import com.example.controllers.model.Composer;
import com.example.controllers.model.Subscriber;
import com.example.controllers.service.ComposerService;
import com.example.controllers.service.SubscriberService;

import jakarta.validation.Valid;

/** Suscribirse a un compositor y anular la suscripcion (enlace que llega en el correo). */
@Controller
public class SubscriptionController {
    private final ComposerService composerService;
    private final SubscriberService subscriberService;

    public SubscriptionController(ComposerService composerService, SubscriberService subscriberService) {
        this.composerService = composerService;
        this.subscriberService = subscriberService;
    }

    @GetMapping("/composer/{stageName}/subscribe")
    public String subscribeForm(@PathVariable String stageName, Model model) {
        model.addAttribute("composer", composerService.getComposer(stageName));
        model.addAttribute("subscriber", new Subscriber());
        return "suscribirseAlCompositorView";
    }

    @PostMapping("/composer/{stageName}/subscribe")
    public String subscribe(@PathVariable String stageName, @Valid @ModelAttribute("subscriber") Subscriber s,
            BindingResult result, Model model, RedirectAttributes ra) {
        Composer c = composerService.getComposer(stageName);
        if (!result.hasErrors()) {
            try {
                subscriberService.subscribe(c.getStageName(), s);
                ra.addFlashAttribute("message", "Te has suscrito a " + c.getStageName() + ". Te avisaremos por email de los cambios.");
                return "redirect:" + UriComponentsBuilder.fromPath("/composer/{n}").buildAndExpand(c.getStageName()).encode().toUriString();
            } catch (DuplicateSubscriberException ex) {
                result.rejectValue("email", "duplicate", ex.getMessage());
            }
        }
        model.addAttribute("composer", c);
        return "suscribirseAlCompositorView";
    }

    @GetMapping("/unsubscribe/{token}")
    public String unsubscribeForm(@PathVariable String token, Model model) {
        model.addAttribute("subscriber", subscriberService.getByToken(token));
        return "anularSuscripcionAlCompositorView";
    }

    @PostMapping("/unsubscribe/{token}")
    public String unsubscribe(@PathVariable String token, RedirectAttributes ra) {
        Subscriber s = subscriberService.unsubscribe(token);
        ra.addFlashAttribute("message", "Suscripción anulada: " + s.getEmail() + " ya no recibirá correos de " + s.getComposerStageName() + ".");
        return "redirect:/";
    }
}
