package com.example.controllers.controller;

import java.time.LocalDate;
import java.util.regex.PatternSyntaxException;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.controllers.model.Composer;
import com.example.controllers.service.ComposerService;

/** Páginas de consulta: inicio, listados, fichas, búsquedas y comparador. */
@Controller
public class MyController {
    private final ComposerService service;

    public MyController(ComposerService service) {
        this.service = service;
    }

    // Va por controlador (y no por WebMvcConfigurer) porque necesita datos
    @GetMapping({ "/", "/home", "/index" })
    public String index(Model model) {
        model.addAttribute("year", LocalDate.now().getYear());
        model.addAttribute("total", service.findAll().size());
        model.addAttribute("totalPieces", service.findAllPieces().size());
        return "indexView";
    }

    @GetMapping("/composers")
    public String composers(Model model) {
        model.addAttribute("title", "Todos los compositores");
        model.addAttribute("composers", service.findAll());
        return "listComposersView";
    }

    // @PathVariable llega ya decodificado (espacios, tildes). Si no existe salta ComposerNotFoundException
    @GetMapping("/composer/{stageName}")
    public String composer(@PathVariable String stageName, Model model) {
        Composer c = service.getComposer(stageName);
        model.addAttribute("composer", c);
        model.addAttribute("pieces", service.findPiecesOf(c.getStageName()));
        return "composerView";
    }

    @GetMapping("/pieces")
    public String allPieces(Model model) {
        model.addAttribute("pieces", service.findAllPieces());
        return "allMusicalPiecesView";
    }

    @GetMapping("/search")
    public String searchComposer(@RequestParam(required = false) String name, Model model) {
        if (name != null) {
            model.addAttribute("name", name);
            try {
                model.addAttribute("results", service.searchComposers(name));
            } catch (PatternSyntaxException e) {
                model.addAttribute("error", "Expresión regular no válida: " + e.getDescription());
            }
        }
        return "searchComposerView";
    }

    @GetMapping("/search/nationality")
    public String searchByNationality(@RequestParam String nationality, Model model) {
        model.addAttribute("title", "Compositores de nacionalidad " + nationality);
        model.addAttribute("composers", service.findByNationality(nationality.trim()));
        return "listComposersView";
    }

    @GetMapping("/pieces/search")
    public String searchPiece(@RequestParam(required = false) String title, Model model) {
        if (title != null) {
            model.addAttribute("title", title);
            try {
                model.addAttribute("results", service.searchPieces(title));
            } catch (PatternSyntaxException e) {
                model.addAttribute("error", "Expresión regular no válida: " + e.getDescription());
            }
        }
        return "searchMusicalPieceView";
    }

    @GetMapping("/compare")
    public String compare(Model model) {
        model.addAttribute("composers", service.findAll());
        return "composerCompareView";
    }

    @GetMapping("/whoIsOlder")
    public String whoIsOlder(@RequestParam String a, @RequestParam String b, Model model) {
        Composer ca = service.findByStageName(a);
        Composer cb = service.findByStageName(b);
        String result;
        if (ca == null || cb == null) {
            result = "Alguno de los compositores no existe.";
        } else if (ca.getBirthDate().isBefore(cb.getBirthDate())) {
            result = ca.getStageName() + " es mayor que " + cb.getStageName();
        } else if (cb.getBirthDate().isBefore(ca.getBirthDate())) {
            result = cb.getStageName() + " es mayor que " + ca.getStageName();
        } else {
            result = "Ambos compositores nacieron el mismo día.";
        }
        model.addAttribute("result", result);
        return "whoIsOlderView";
    }
}
