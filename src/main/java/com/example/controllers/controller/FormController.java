package com.example.controllers.controller;

import java.util.List;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.controllers.config.MessagesConfig;
import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Instrumentation;
import com.example.controllers.domain.MusicalPiece;
import com.example.controllers.dto.ComposerDto;
import com.example.controllers.exception.ComposerNotFoundException;
import com.example.controllers.exception.CsvException;
import com.example.controllers.exception.DuplicateComposerException;
import com.example.controllers.exception.DuplicatePieceException;
import com.example.controllers.exception.InvalidFileException;
import com.example.controllers.exception.PremiereBeforeBirthException;
import com.example.controllers.service.ComposerService;
import com.example.controllers.service.EmailService;
import com.example.controllers.service.FileStorageService;
import com.example.controllers.service.SubscriberService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
public class FormController {
    private static final String PENDING = "pendingPiece";

    private final ComposerService service;
    private final SubscriberService subscriberService;
    private final FileStorageService fileStorageService;
    private final EmailService emailService;
    private final MessagesConfig messages;

    private String txtError = null;

    public FormController(ComposerService service, SubscriberService subscriberService,
            FileStorageService fileStorageService, EmailService emailService, MessagesConfig messages) {
        this.service = service;
        this.subscriberService = subscriberService;
        this.fileStorageService = fileStorageService;
        this.emailService = emailService;
        this.messages = messages;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @ModelAttribute("composers")
    public List<Composer> composers() {
        return service.findAll();
    }

    @ModelAttribute("instrumentations")
    public Instrumentation[] instrumentations() {
        return Instrumentation.values();
    }

    private static String redirect(String path, Object... vars) {
        return "redirect:" + UriComponentsBuilder.fromPath(path).buildAndExpand(vars).encode().toUriString();
    }


    private String errorView(Model model, RuntimeException ex, String formUrl, String formText) {
        log.error("Error al dar de alta: {}", ex.getMessage());
        model.addAttribute("txtErr", ex.getMessage());
        model.addAttribute("formUrl", formUrl);
        model.addAttribute("formText", formText);
        return "errorView";
    }

    private static int errorCode(RuntimeException ex) {
        if (ex instanceof DuplicateComposerException) return 1;
        if (ex instanceof DuplicatePieceException) return 2;
        if (ex instanceof ComposerNotFoundException) return 3;
        if (ex instanceof InvalidFileException) return 4;
        if (ex instanceof CsvException) return 5;
        if (ex instanceof PremiereBeforeBirthException) return 6;
        return 0;
    }

    private void addError(Model model, Integer err) {
        if (err != null) {
            String msg = messages.error(err);
            if (txtError != null) msg += ". " + txtError;
            model.addAttribute("txtErr", msg);
        }
        txtError = null;
    }

    private String redirectWithError(String path, Object var, RuntimeException ex) {
        log.error("Error al editar ({}): {}", errorCode(ex), ex.getMessage());
        txtError = ex.getMessage();
        return "redirect:" + UriComponentsBuilder.fromPath(path).queryParam("err", errorCode(ex))
                .buildAndExpand(var).encode().toUriString();
    }


    @GetMapping("/composers/new")
    public String newComposer(@RequestParam(required = false) String name,
            @RequestParam(defaultValue = "false") boolean pending, HttpSession session, Model model) {
        log.info("GET /composers/new");
        if (!pending) session.removeAttribute(PENDING);
        return composerForm(model, ComposerDto.empty(name), null, null, messages.get("form.composer.new"));
    }

    @PostMapping("/composers/new")
    public String addComposer(@Valid @ModelAttribute("composer") ComposerDto dto, BindingResult result,
            HttpSession session, RedirectAttributes ra, Model model) {
        log.info("POST /composers/new");
        if (result.hasErrors()) return composerForm(model, null, null, null, messages.get("form.composer.new"));
        Composer c;
        String msg;
        try {
            c = service.addComposer(dto);
            msg = messages.get("ok.composerSaved", c.getStageName());
            MusicalPiece pending = (MusicalPiece) session.getAttribute(PENDING);
            if (pending != null) {
                session.removeAttribute(PENDING);
                pending.setComposerStageName(c.getStageName());
                service.addPiece(pending);
                msg += " " + messages.get("ok.pieceSaved", pending.getTitle());
            }
        } catch (RuntimeException ex) {
            return errorView(model, ex, "/composers/new", messages.get("error.link.composerForm"));
        }
        ra.addFlashAttribute("message", msg);
        return redirect("/composer/{name}", c.getStageName());
    }

    @GetMapping("/composer/{stageName}/edit")
    public String editComposer(@PathVariable String stageName, @RequestParam(required = false) Integer err, Model model) {
        log.info("GET /composer/{}/edit", stageName);
        Composer c = service.getComposer(stageName);
        addError(model, err);
        return composerForm(model, ComposerDto.from(c), c.getStageName(), c.getImage(), messages.get("form.composer.edit"));
    }

    @PostMapping("/composer/{stageName}/edit")
    public String updateComposer(@PathVariable String stageName, @Valid @ModelAttribute("composer") ComposerDto dto,
            BindingResult result, @RequestParam(required = false) MultipartFile imageFile, RedirectAttributes ra, Model model) {
        log.info("POST /composer/{}/edit", stageName);
        Composer old = service.getComposer(stageName);
        if (result.hasErrors()) return composerForm(model, null, stageName, old.getImage(), messages.get("form.composer.edit"));
        String newImage = null;
        Composer c;
        try {
            if (imageFile != null && !imageFile.isEmpty()) newImage = fileStorageService.store(imageFile);
            c = service.updateComposer(stageName, dto, newImage);
        } catch (RuntimeException ex) {
            if (newImage != null) fileStorageService.delete(newImage);
            return redirectWithError("/composer/{n}/edit", stageName, ex);
        }
        if (newImage != null) deleteImage(old.getImage());
        subscriberService.renameComposer(old.getStageName(), c.getStageName());
        notifySubscribers(c, newImage);
        ra.addFlashAttribute("message", messages.get("ok.composerUpdated", c.getStageName()));
        return redirect("/composer/{name}", c.getStageName());
    }


    @GetMapping("/composer/{stageName}/image")
    public String imageForm(@PathVariable String stageName, Model model) {
        log.info("GET /composer/{}/image", stageName);
        model.addAttribute("composer", service.getComposer(stageName));
        return "composerImageView";
    }

    @PostMapping("/composer/{stageName}/image")
    public String uploadImage(@PathVariable String stageName, @RequestParam MultipartFile imageFile, RedirectAttributes ra) {
        log.info("POST /composer/{}/image", stageName);
        Composer c = service.getComposer(stageName);
        String stored = fileStorageService.store(imageFile);
        String oldImage = c.getImage();
        service.setImage(c.getStageName(), stored);
        deleteImage(oldImage);
        notifySubscribers(service.getComposer(stageName), stored);
        ra.addFlashAttribute("message", messages.get("ok.imageSaved"));
        return redirect("/composer/{name}", c.getStageName());
    }

    private void deleteImage(String image) {
        if (image == null) return;
        try {
            fileStorageService.delete(image);
        } catch (InvalidFileException e) {
        }
    }

    private void notifySubscribers(Composer c, String newImage) {
        subscriberService.findByComposer(c.getStageName()).forEach(s -> emailService.sendComposerUpdated(s, c,
                newImage == null ? null : fileStorageService.getPath(newImage)));
    }

    @PostMapping("/composer/{stageName}/delete")
    public String deleteComposer(@PathVariable String stageName, RedirectAttributes ra) {
        log.info("POST /composer/{}/delete", stageName);
        Composer c = service.getComposer(stageName);
        int pieces = service.deleteComposer(stageName);
        subscriberService.deleteByComposer(c.getStageName());
        deleteImage(c.getImage());
        ra.addFlashAttribute("message", messages.get("ok.composerDeleted", c.getStageName(), pieces));
        return "redirect:/composers";
    }

    private String composerForm(Model model, ComposerDto dto, String originalKey, String image, String heading) {
        if (dto != null) model.addAttribute("composer", dto);
        model.addAttribute("originalKey", originalKey);
        model.addAttribute("image", image);
        model.addAttribute("heading", heading);
        return "composerFormView";
    }


    @GetMapping("/pieces/new")
    public String newPiece(@RequestParam(required = false) String composer, Model model) {
        log.info("GET /pieces/new");
        MusicalPiece p = new MusicalPiece();
        p.setComposerStageName(composer);
        return pieceForm(model, p, null, messages.get("form.piece.new"));
    }

    @PostMapping("/pieces/new")
    public String addPiece(@Valid @ModelAttribute("piece") MusicalPiece p, BindingResult result,
            @RequestParam(defaultValue = "false") boolean newComposer, @RequestParam(required = false) String newComposerName,
            HttpSession session, RedirectAttributes ra, Model model) {
        log.info("POST /pieces/new");
        if (newComposer) {
            String name = newComposerName == null ? null : newComposerName.trim();
            p.setComposerStageName(null);
            if (name == null || name.isEmpty()) {
                result.rejectValue("composerStageName", "required", messages.get("error.writeComposer"));
            } else if (service.findByStageName(name) != null) {
                result.rejectValue("composerStageName", "exists", messages.get("error.composerExists"));
            } else if (!result.hasErrors()) {
                session.setAttribute(PENDING, p);
                return "redirect:" + UriComponentsBuilder.fromPath("/composers/new").queryParam("name", "{n}")
                        .queryParam("pending", true).buildAndExpand(name).encode().toUriString();
            }
        } else {
            checkComposerExists(p, result);
            if (!result.hasErrors()) {
                try {
                    service.addPiece(p);
                } catch (RuntimeException ex) {
                    return errorView(model, ex, "/pieces/new", messages.get("error.link.pieceForm"));
                }
                ra.addFlashAttribute("message", messages.get("ok.pieceSaved", p.getTitle()));
                return redirect("/composer/{name}", p.getComposerStageName());
            }
        }
        model.addAttribute("newComposer", newComposer);
        model.addAttribute("newComposerName", newComposerName);
        return pieceForm(model, null, null, messages.get("form.piece.new"));
    }

    @GetMapping("/pieces/{id}/edit")
    public String editPiece(@PathVariable int id, @RequestParam(required = false) Integer err, Model model) {
        log.info("GET /pieces/{}/edit", id);
        MusicalPiece p = service.getPiece(id);
        addError(model, err);
        return pieceForm(model, p, id, messages.get("form.piece.edit"));
    }

    @PostMapping("/pieces/{id}/edit")
    public String updatePiece(@PathVariable int id, @Valid @ModelAttribute("piece") MusicalPiece p,
            BindingResult result, RedirectAttributes ra, Model model) {
        log.info("POST /pieces/{}/edit", id);
        service.getPiece(id);
        if (result.hasErrors()) return pieceForm(model, null, id, messages.get("form.piece.edit"));
        try {
            service.updatePiece(id, p);
        } catch (RuntimeException ex) {
            return redirectWithError("/pieces/{id}/edit", id, ex);
        }
        Composer c = service.getComposer(p.getComposerStageName());
        ra.addFlashAttribute("message", messages.get("ok.pieceUpdated", p.getTitle()));
        return redirect("/composer/{name}", c.getStageName());
    }

    @PostMapping("/pieces/{id}/delete")
    public String deletePiece(@PathVariable int id, RedirectAttributes ra) {
        log.info("POST /pieces/{}/delete", id);
        MusicalPiece p = service.getPiece(id);
        service.deletePiece(id);
        ra.addFlashAttribute("message", messages.get("ok.pieceDeleted", p.getTitle()));
        return "redirect:/pieces";
    }

    private void checkComposerExists(MusicalPiece p, BindingResult result) {
        Composer c = service.findByStageName(p.getComposerStageName());
        if (c == null) {
            result.rejectValue("composerStageName", "unknown", messages.get("error.chooseComposer"));
        } else {
            p.setComposerStageName(c.getStageName());
        }
    }

    private String pieceForm(Model model, MusicalPiece target, Integer id, String heading) {
        if (target != null) model.addAttribute("piece", target);
        model.addAttribute("pieceId", id);
        model.addAttribute("heading", heading);
        return "pieceFormView";
    }
}
