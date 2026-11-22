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

import com.example.controllers.exception.ComposerNotFoundException;
import com.example.controllers.exception.CsvException;
import com.example.controllers.exception.DuplicateComposerException;
import com.example.controllers.exception.DuplicatePieceException;
import com.example.controllers.exception.InvalidFileException;
import com.example.controllers.model.Composer;
import com.example.controllers.model.Instrumentation;
import com.example.controllers.model.MusicalPiece;
import com.example.controllers.service.ComposerService;
import com.example.controllers.service.EmailService;
import com.example.controllers.service.FileStorageService;
import com.example.controllers.service.SubscriberService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/** Formularios de alta, edición y borrado. Todos los POST terminan en redirect (POST-redirect-GET). */
@Controller
public class FormController {
    // Obra pendiente de registrar cuando el compositor aún no existe (extensión)
    private static final String PENDING = "pendingPiece";

    private final ComposerService service;
    private final SubscriberService subscriberService;
    private final FileStorageService fileStorageService;
    private final EmailService emailService;

    // Variable "global" con el mensaje de la ultima excepcion (actividad 3 de error management).
    // Ojo: el controlador es un singleton, asi que la comparten todos los usuarios
    private String txtError = null;

    public FormController(ComposerService service, SubscriberService subscriberService,
            FileStorageService fileStorageService, EmailService emailService) {
        this.service = service;
        this.subscriberService = subscriberService;
        this.fileStorageService = fileStorageService;
        this.emailService = emailService;
    }

    // Cadenas vacías -> null y sin espacios sobrantes
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.setDisallowedFields("image"); // la imagen solo se cambia subiendo un fichero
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

    // ---- errores ----

    // errorView (actividad 1): se usa al crear compositores y obras
    private String errorView(Model model, RuntimeException ex, String formUrl, String formText) {
        model.addAttribute("txtErr", ex.getMessage());
        model.addAttribute("formUrl", formUrl);
        model.addAttribute("formText", formText);
        return "errorView";
    }

    // Clasifico las excepciones en codigos para pasarlos en la URL del redirect (actividad 2)
    private static int errorCode(RuntimeException ex) {
        if (ex instanceof DuplicateComposerException) return 1;
        if (ex instanceof DuplicatePieceException) return 2;
        if (ex instanceof ComposerNotFoundException) return 3;
        if (ex instanceof InvalidFileException) return 4;
        if (ex instanceof CsvException) return 5;
        return 0;
    }

    private static String errorText(int err) {
        switch (err) {
            case 1:
                return "Ya existe otro compositor con ese nombre artístico";
            case 2:
                return "Ese compositor ya tiene una obra con ese título";
            case 3:
                return "El compositor elegido no existe";
            case 4:
                return "La imagen no es válida";
            case 5:
                return "No se han podido guardar los datos";
            default:
                return "Error desconocido";
        }
    }

    // Mensaje que sale arriba en rojo: el texto del codigo + el mensaje de la excepcion (variable global)
    private void addError(Model model, Integer err) {
        if (err != null) {
            String msg = errorText(err);
            if (txtError != null) msg += ". " + txtError;
            model.addAttribute("txtErr", msg);
        }
        txtError = null; // se resetea para la siguiente vez
    }

    private String redirectWithError(String path, Object var, RuntimeException ex) {
        txtError = ex.getMessage();
        return "redirect:" + UriComponentsBuilder.fromPath(path).queryParam("err", errorCode(ex))
                .buildAndExpand(var).encode().toUriString();
    }

    // ---- compositores ----

    @GetMapping("/composers/new")
    public String newComposer(@RequestParam(required = false) String name,
            @RequestParam(defaultValue = "false") boolean pending, HttpSession session, Model model) {
        if (!pending) session.removeAttribute(PENDING); // entrar a mano descarta una obra pendiente antigua
        Composer c = new Composer();
        c.setName(name);
        c.setStageName(name);
        return composerForm(model, c, null, "Nuevo compositor");
    }

    @PostMapping("/composers/new")
    public String addComposer(@Valid @ModelAttribute("composer") Composer c, BindingResult result,
            HttpSession session, RedirectAttributes ra, Model model) {
        if (result.hasErrors()) return composerForm(model, null, null, "Nuevo compositor");
        c.normalizeNames();
        String msg = "Compositor guardado: " + c.getStageName() + ".";
        try {
            service.addComposer(c);
            MusicalPiece pending = (MusicalPiece) session.getAttribute(PENDING);
            if (pending != null) {
                session.removeAttribute(PENDING);
                pending.setComposerStageName(c.getStageName());
                service.addPiece(pending);
                msg += " Obra registrada: " + pending.getTitle() + ".";
            }
        } catch (RuntimeException ex) {
            return errorView(model, ex, "/composers/new", "Volver al formulario de compositor");
        }
        ra.addFlashAttribute("message", msg);
        return redirect("/composer/{name}", c.getStageName());
    }

    @GetMapping("/composer/{stageName}/edit")
    public String editComposer(@PathVariable String stageName, @RequestParam(required = false) Integer err, Model model) {
        Composer c = service.getComposer(stageName); // si no existe lo recoge el ControllerAdvice
        addError(model, err);
        return composerForm(model, c, c.getStageName(), "Editar compositor");
    }

    @PostMapping("/composer/{stageName}/edit")
    public String updateComposer(@PathVariable String stageName, @Valid @ModelAttribute("composer") Composer c,
            BindingResult result, @RequestParam(required = false) MultipartFile imageFile, RedirectAttributes ra, Model model) {
        Composer old = service.getComposer(stageName);
        if (result.hasErrors()) return composerForm(model, null, stageName, "Editar compositor");
        c.normalizeNames();
        c.setImage(old.getImage());
        String newImage = null;
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                newImage = fileStorageService.store(imageFile);
                c.setImage(newImage);
            }
            service.updateComposer(stageName, c);
        } catch (RuntimeException ex) {
            if (newImage != null) fileStorageService.delete(newImage); // no dejo la imagen huerfana
            return redirectWithError("/composer/{n}/edit", stageName, ex);
        }
        if (newImage != null) deleteImage(old.getImage());
        subscriberService.renameComposer(old.getStageName(), c.getStageName());
        notifySubscribers(c, newImage);
        ra.addFlashAttribute("message", "Compositor actualizado: " + c.getStageName() + ".");
        return redirect("/composer/{name}", c.getStageName());
    }

    // ---- imagen del compositor ----

    @GetMapping("/composer/{stageName}/image")
    public String imageForm(@PathVariable String stageName, Model model) {
        model.addAttribute("composer", service.getComposer(stageName));
        return "composerImageView";
    }

    // Si la imagen no vale salta InvalidFileException y la recoge el ControllerAdvice
    @PostMapping("/composer/{stageName}/image")
    public String uploadImage(@PathVariable String stageName, @RequestParam MultipartFile imageFile, RedirectAttributes ra) {
        Composer c = service.getComposer(stageName);
        String stored = fileStorageService.store(imageFile);
        service.setImage(c.getStageName(), stored);
        deleteImage(c.getImage());
        c.setImage(stored);
        notifySubscribers(c, stored);
        ra.addFlashAttribute("message", "Imagen guardada.");
        return redirect("/composer/{name}", c.getStageName());
    }

    private void deleteImage(String image) {
        if (image == null) return;
        try {
            fileStorageService.delete(image);
        } catch (InvalidFileException e) {
            // si ya no estaba no pasa nada
        }
    }

    // Avisa por correo a los suscriptores (el envio es asincrono, no se espera)
    private void notifySubscribers(Composer c, String newImage) {
        subscriberService.findByComposer(c.getStageName()).forEach(s -> emailService.sendComposerUpdated(s, c,
                newImage == null ? null : fileStorageService.getPath(newImage)));
    }

    @PostMapping("/composer/{stageName}/delete")
    public String deleteComposer(@PathVariable String stageName, RedirectAttributes ra) {
        Composer c = service.getComposer(stageName);
        int pieces = service.deleteComposer(stageName);
        subscriberService.deleteByComposer(c.getStageName());
        deleteImage(c.getImage());
        ra.addFlashAttribute("message", "Compositor borrado: " + c.getStageName() + " (" + pieces + " obras borradas).");
        return "redirect:/composers";
    }

    // target == null: se reutiliza el objeto que ya está en el modelo (el del formulario con errores)
    private String composerForm(Model model, Composer target, String originalKey, String heading) {
        if (target != null) model.addAttribute("composer", target);
        model.addAttribute("originalKey", originalKey); // null = alta
        model.addAttribute("heading", heading);
        return "composerFormView";
    }

    // ---- obras ----

    @GetMapping("/pieces/new")
    public String newPiece(@RequestParam(required = false) String composer, Model model) {
        MusicalPiece p = new MusicalPiece();
        p.setComposerStageName(composer);
        return pieceForm(model, p, null, "Nueva obra");
    }

    @PostMapping("/pieces/new")
    public String addPiece(@Valid @ModelAttribute("piece") MusicalPiece p, BindingResult result,
            @RequestParam(defaultValue = "false") boolean newComposer, @RequestParam(required = false) String newComposerName,
            HttpSession session, RedirectAttributes ra, Model model) {
        if (newComposer) {
            // Con el checkbox activo se ignora el desplegable
            String name = newComposerName == null ? null : newComposerName.trim();
            p.setComposerStageName(null);
            if (name == null || name.isEmpty()) {
                result.rejectValue("composerStageName", "required", "Escribe el nombre del compositor");
            } else if (service.findByStageName(name) != null) {
                result.rejectValue("composerStageName", "exists", "Ese compositor ya existe: desmarca la casilla y elígelo en la lista");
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
                    return errorView(model, ex, "/pieces/new", "Volver al formulario de obra");
                }
                ra.addFlashAttribute("message", "Obra guardada: " + p.getTitle() + ".");
                return redirect("/composer/{name}", p.getComposerStageName());
            }
        }
        model.addAttribute("newComposer", newComposer);
        model.addAttribute("newComposerName", newComposerName);
        return pieceForm(model, null, null, "Nueva obra");
    }

    @GetMapping("/pieces/{id}/edit")
    public String editPiece(@PathVariable int id, @RequestParam(required = false) Integer err, Model model) {
        MusicalPiece p = service.getPiece(id);
        addError(model, err);
        return pieceForm(model, p, id, "Editar obra");
    }

    @PostMapping("/pieces/{id}/edit")
    public String updatePiece(@PathVariable int id, @Valid @ModelAttribute("piece") MusicalPiece p,
            BindingResult result, RedirectAttributes ra, Model model) {
        service.getPiece(id);
        if (result.hasErrors()) return pieceForm(model, null, id, "Editar obra");
        try {
            service.updatePiece(id, p);
        } catch (RuntimeException ex) {
            return redirectWithError("/pieces/{id}/edit", id, ex);
        }
        Composer c = service.getComposer(p.getComposerStageName());
        ra.addFlashAttribute("message", "Obra actualizada: " + p.getTitle() + ".");
        return redirect("/composer/{name}", c.getStageName());
    }

    @PostMapping("/pieces/{id}/delete")
    public String deletePiece(@PathVariable int id, RedirectAttributes ra) {
        MusicalPiece p = service.getPiece(id);
        service.deletePiece(id);
        ra.addFlashAttribute("message", "Obra borrada: " + p.getTitle() + ".");
        return "redirect:/pieces";
    }

    // El compositor elegido en el desplegable debe estar registrado
    private void checkComposerExists(MusicalPiece p, BindingResult result) {
        Composer c = service.findByStageName(p.getComposerStageName());
        if (c == null) {
            result.rejectValue("composerStageName", "unknown", "Elige un compositor registrado");
        } else {
            p.setComposerStageName(c.getStageName()); // con la capitalización guardada
        }
    }

    private String pieceForm(Model model, MusicalPiece target, Integer id, String heading) {
        if (target != null) model.addAttribute("piece", target);
        model.addAttribute("pieceId", id); // null = alta
        model.addAttribute("heading", heading);
        return "pieceFormView";
    }
}
