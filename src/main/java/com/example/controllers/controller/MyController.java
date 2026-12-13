package com.example.controllers.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.PatternSyntaxException;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.controllers.config.MessagesConfig;
import com.example.controllers.config.VersionConfig;
import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Instrumentation;
import com.example.controllers.domain.MusicalPiece;
import com.example.controllers.dto.SearchDto;
import com.example.controllers.service.ComposerService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
public class MyController {
    private final ComposerService service;
    private final MessagesConfig messages;
    private final VersionConfig versionConfig;

    public MyController(ComposerService service, MessagesConfig messages, VersionConfig versionConfig) {
        this.service = service;
        this.messages = messages;
        this.versionConfig = versionConfig;
    }

    @GetMapping({ "/", "/home", "/index" })
    public String index(Model model) {
        log.info("GET / (inicio)");
        model.addAttribute("welcome", messages.get("welcome.index"));
        model.addAttribute("version", versionConfig.getVersion());
        model.addAttribute("year", LocalDate.now().getYear());
        model.addAttribute("total", service.countComposers());
        model.addAttribute("totalPieces", service.countPieces());
        return "indexView";
    }


    @GetMapping("/composers")
    public String composers(Model model) {
        log.info("GET /composers");
        return composerList(model, messages.get("list.composers.all"), service.findAll(), SearchDto.empty(), null);
    }

    @PostMapping("/composers/findByName")
    public String findComposersByName(@ModelAttribute("findForm") SearchDto findForm, Model model) {
        log.info("POST /composers/findByName texto='{}'", findForm.text());
        return composerList(model, messages.get("list.composers.byName", findForm.text() == null ? "" : findForm.text()),
                service.searchByName(findForm.text()), findForm, null);
    }

    @GetMapping("/composers/nationality/{nationality}")
    public String findComposersByNationality(@PathVariable String nationality, Model model) {
        log.info("GET /composers/nationality/{}", nationality);
        return composerList(model, messages.get("list.composers.byNationality", nationality), service.findByNationality(nationality),
                SearchDto.empty(), nationality);
    }

    private String composerList(Model model, String title, List<Composer> composers, SearchDto findForm, String nationality) {
        model.addAttribute("welcome", messages.get("welcome.composers"));
        model.addAttribute("title", title);
        model.addAttribute("composers", composers);
        model.addAttribute("findForm", findForm);
        model.addAttribute("nationalities", service.getNationalities());
        model.addAttribute("selectedNationality", nationality);
        return "listComposersView";
    }

    @GetMapping("/composer/{stageName}")
    public String composer(@PathVariable String stageName, Model model) {
        log.info("GET /composer/{}", stageName);
        Composer c = service.getComposer(stageName);
        model.addAttribute("composer", c);
        model.addAttribute("pieces", service.findPiecesOf(c.getStageName()));
        return "composerView";
    }


    @GetMapping("/pieces")
    public String allPieces(Model model) {
        log.info("GET /pieces");
        return pieceList(model, messages.get("list.pieces.all"), service.findAllPieces(), SearchDto.empty(), null);
    }

    @PostMapping("/pieces/findByTitle")
    public String findPiecesByTitle(@ModelAttribute("findForm") SearchDto findForm, Model model) {
        log.info("POST /pieces/findByTitle texto='{}'", findForm.text());
        return pieceList(model, messages.get("list.pieces.byTitle", findForm.text() == null ? "" : findForm.text()),
                service.searchPiecesByTitle(findForm.text()), findForm, null);
    }

    @GetMapping("/pieces/instrumentation/{instrumentation}")
    public String findPiecesByInstrumentation(@PathVariable Instrumentation instrumentation, Model model) {
        log.info("GET /pieces/instrumentation/{}", instrumentation);
        return pieceList(model, messages.get("list.pieces.byInstrumentation", messages.get("instrumentation." + instrumentation).toLowerCase()),
                service.findPiecesByInstrumentation(instrumentation), SearchDto.empty(), instrumentation);
    }

    private String pieceList(Model model, String title, List<MusicalPiece> pieces, SearchDto findForm, Instrumentation selected) {
        model.addAttribute("welcome", messages.get("welcome.pieces"));
        model.addAttribute("title", title);
        model.addAttribute("pieces", pieces);
        model.addAttribute("findForm", findForm);
        model.addAttribute("instrumentations", Instrumentation.values());
        model.addAttribute("selectedInstrumentation", selected);
        return "allMusicalPiecesView";
    }


    @GetMapping("/search")
    public String searchComposer(@RequestParam(required = false) String name, Model model) {
        log.info("GET /search name={}", name);
        if (name != null) {
            model.addAttribute("name", name);
            try {
                model.addAttribute("results", service.searchComposers(name));
            } catch (PatternSyntaxException e) {
                log.error("Expresión regular no válida: {}", name);
                model.addAttribute("error", messages.get("search.invalidRegex", e.getDescription()));
            }
        }
        return "searchComposerView";
    }

    @GetMapping("/pieces/search")
    public String searchPiece(@RequestParam(required = false) String title, Model model) {
        log.info("GET /pieces/search title={}", title);
        if (title != null) {
            model.addAttribute("title", title);
            try {
                model.addAttribute("results", service.searchPieces(title));
            } catch (PatternSyntaxException e) {
                log.error("Expresión regular no válida: {}", title);
                model.addAttribute("error", messages.get("search.invalidRegex", e.getDescription()));
            }
        }
        return "searchMusicalPieceView";
    }

    @GetMapping("/compare")
    public String compare(Model model) {
        log.info("GET /compare");
        model.addAttribute("composers", service.findAll());
        return "composerCompareView";
    }

    @GetMapping("/whoIsOlder")
    public String whoIsOlder(@RequestParam String a, @RequestParam String b, Model model) {
        log.info("GET /whoIsOlder a={} b={}", a, b);
        Composer ca = service.findByStageName(a);
        Composer cb = service.findByStageName(b);
        String result;
        if (ca == null || cb == null) {
            result = messages.get("older.missing");
        } else if (ca.getBirthDate().isBefore(cb.getBirthDate())) {
            result = messages.get("older.result", ca.getStageName(), cb.getStageName());
        } else if (cb.getBirthDate().isBefore(ca.getBirthDate())) {
            result = messages.get("older.result", cb.getStageName(), ca.getStageName());
        } else {
            result = messages.get("older.same");
        }
        model.addAttribute("result", result);
        return "whoIsOlderView";
    }
}
