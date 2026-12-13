package com.example.controllers;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.controllers.config.EmailConfig;
import com.example.controllers.config.MessagesConfig;
import com.example.controllers.config.VersionConfig;
import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Language;
import com.example.controllers.domain.MusicalPiece;
import com.example.controllers.domain.Subscriber;
import com.example.controllers.dto.SubscriberDto;
import com.example.controllers.repository.ComposerRepository;
import com.example.controllers.repository.MusicalPieceRepository;
import com.example.controllers.repository.SubscriberRepository;
import com.example.controllers.service.ComposerService;
import com.example.controllers.service.EmailService;
import com.example.controllers.service.SubscriberService;

@SpringBootTest
@AutoConfigureMockMvc
class ComposersAppTest {
    // Carpeta temporal: los tests nunca tocan data/
    static final Path DIR = tempDir();

    static Path tempDir() {
        try {
            return Files.createTempDirectory("composers-test");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("app.data-dir", DIR::toString);
        r.add("app.upload-dir", () -> DIR.resolve("uploads").toString());
        r.add("spring.mail.host", () -> "localhost"); // los correos fallan (no hay servidor) pero solo se escribe en el log
        r.add("spring.mail.port", () -> "1");
    }

    @Autowired MockMvc mvc;
    @Autowired ComposerService service;
    @Autowired SubscriberService subscriberService;
    @Autowired EmailService emailService;
    @Autowired ComposerRepository composerRepository;
    @Autowired MusicalPieceRepository pieceRepository;
    @Autowired SubscriberRepository subscriberRepository;
    @Autowired MessagesConfig messages;
    @Autowired EmailConfig emailConfig;
    @Autowired VersionConfig versionConfig;

    // Antes de cada test: los csv iniciales y los repositorios recargados
    @BeforeEach
    void freshData() throws IOException {
        for (String f : new String[] { "composers.csv", "musicalPieces.csv" }) {
            try (InputStream in = new ClassPathResource("data/" + f).getInputStream()) {
                Files.copy(in, DIR.resolve(f), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.deleteIfExists(DIR.resolve("subscribers.csv"));
        composerRepository.loadFromCsv();
        pieceRepository.loadFromCsv();
        subscriberRepository.loadFromCsv();
    }

    private MockHttpServletRequestBuilder composerPost(String url, String stage, String birth, String death) {
        return post(url).param("stageName", stage).param("name", stage).param("birthDate", birth)
                .param("deathDate", death).param("nationality", "Francesa").param("birthPlace", "Lyon");
    }

    private MockHttpServletRequestBuilder piecePost(String title, String composer, String premiere) {
        return post("/pieces/new").param("title", title).param("composerStageName", composer)
                .param("instrumentation", "PIANO").param("premiere", premiere).param("registrationDate", "2026-12-01");
    }

    // ---- 5.2: repositorios y CommandLineRunner ----

    @Test
    void repositoriesAreLoadedFromCsv() {
        assertEquals(14, composerRepository.count());
        assertEquals(33, pieceRepository.count());
        assertTrue(composerRepository.findById("frédéric chopin").isPresent()); // clave sin mayúsculas
    }

    @Test
    void repositoryWritesCsvAfterEachChange() throws IOException {
        composerRepository.deleteById("Hans Zimmer");
        assertFalse(Files.readString(DIR.resolve("composers.csv"), StandardCharsets.UTF_8).contains("Hans Zimmer"));
        assertEquals(13, composerRepository.loadFromCsv());
    }

    @Test
    void crudUrisWithPathVariable() throws Exception {
        mvc.perform(get("/composer/Claude Debussy")).andExpect(status().isOk()).andExpect(content().string(containsString("Achille-Claude")));
        mvc.perform(get("/composer/Nadie")).andExpect(status().isNotFound());
        mvc.perform(get("/pieces/1/edit")).andExpect(status().isOk());
        mvc.perform(post("/pieces/1/delete")).andExpect(redirectedUrl("/pieces"));
        assertFalse(pieceRepository.existsById(1));
    }

    // ---- 5.2: DTO del formulario de compositor ----

    @Test
    void addComposerFromDtoSetsHiddenAttributes() throws Exception {
        mvc.perform(composerPost("/composers/new", "Erik Satie", "1866-05-17", "1925-07-01"))
                .andExpect(redirectedUrl("/composer/Erik%20Satie"));
        Composer c = service.getComposer("Erik Satie");
        assertEquals(LocalDate.now(), c.getRegistrationDate()); // asignado a mano en el servicio
        assertEquals(versionConfig.getVersion(), c.getCreatedInVersion()); // version.properties
        assertTrue(Files.readString(DIR.resolve("composers.csv"), StandardCharsets.UTF_8)
                .contains("Erik Satie,Erik Satie,,1866-05-17,1925-07-01,Francesa,Lyon,,,," + LocalDate.now() + ",1"));
    }

    @Test
    void composerDtoValidation() throws Exception {
        mvc.perform(post("/composers/new").param("name", "").param("stageName", ""))
                .andExpect(status().isOk()).andExpect(view().name("composerFormView"))
                .andExpect(model().attributeHasFieldErrors("composer", "birthDate", "nationality", "nameGiven"));
    }

    @Test
    void editKeepsImageRegistrationAndVersion() throws Exception {
        service.setImage("Hans Zimmer", "foto.png");
        mvc.perform(composerPost("/composer/Hans Zimmer/edit", "Hans Zimmer", "1957-09-12", ""))
                .andExpect(redirectedUrl("/composer/Hans%20Zimmer"));
        Composer c = service.getComposer("Hans Zimmer");
        assertEquals("foto.png", c.getImage());
        assertEquals(LocalDate.of(2026, 10, 30), c.getRegistrationDate());
        assertEquals(1, c.getCreatedInVersion());
    }

    // ---- 5.3: campo oculto en el formulario de obras ----

    @Test
    void pieceFormHasHiddenRegistrationDate() throws Exception {
        mvc.perform(get("/pieces/new"))
                .andExpect(content().string(containsString("type=\"hidden\" id=\"registrationDate\" name=\"registrationDate\" value=\"" + LocalDate.now())));
        mvc.perform(piecePost("Gymnopédie n.º 1", "Claude Debussy", "1900-01-01")).andExpect(status().is3xxRedirection());
        MusicalPiece p = service.findPiecesOf("Claude Debussy").stream().filter(m -> m.getTitle().startsWith("Gymnop")).findFirst().orElseThrow();
        assertEquals(LocalDate.of(2026, 12, 1), p.getRegistrationDate()); // el valor que venía en el campo oculto
    }

    // ---- 5.1: nueva regla de negocio ----

    @Test
    void premiereBeforeBirthIsRejected() throws Exception {
        mvc.perform(piecePost("Obra imposible", "Hans Zimmer", "1950-01-01"))
                .andExpect(view().name("errorView")).andExpect(model().attribute("txtErr", containsString("nació en 1957-09-12")));
        assertTrue(service.findPiecesOf("Hans Zimmer").stream().noneMatch(p -> p.getTitle().equals("Obra imposible")));
    }

    @Test
    void premiereBeforeBirthOnEditRedirectsWithCode6() throws Exception {
        int id = service.findPiecesOf("Hans Zimmer").get(0).getId();
        mvc.perform(post("/pieces/" + id + "/edit").param("title", "Otra").param("composerStageName", "Hans Zimmer")
                .param("instrumentation", "ORCHESTRA").param("premiere", "1900-01-01"))
                .andExpect(redirectedUrl("/pieces/" + id + "/edit?err=6"));
        mvc.perform(get("/pieces/" + id + "/edit").param("err", "6"))
                .andExpect(model().attribute("txtErr", containsString(messages.error(6))));
    }

    @Test
    void premiereAfterDeathIsOnlyAWarning() throws Exception {
        mvc.perform(piecePost("Obra póstuma", "Gustav Mahler", "1920-01-01")).andExpect(status().is3xxRedirection());
        assertTrue(service.findPiecesOf("Gustav Mahler").stream().anyMatch(p -> p.getTitle().equals("Obra póstuma")));
    }

    // ---- 5.2: filtros ----

    @Test
    void textFilterByName() throws Exception {
        mvc.perform(post("/composers/findByName").param("text", "FRANZ"))
                .andExpect(model().attribute("composers", service.searchByName("franz")))
                .andExpect(content().string(containsString("Franz Liszt")))
                .andExpect(content().string(not(containsString(">Hans Zimmer<"))));
        assertEquals(2, service.searchByName("franz").size());
    }

    @Test
    void listFilterByNationality() throws Exception {
        mvc.perform(get("/composers/nationality/Alemana"))
                .andExpect(content().string(containsString("<option value=\"Alemana\" selected=\"selected\">")));
        assertTrue(service.findByNationality("Alemana").stream().allMatch(c -> c.getNationality().equals("Alemana")));
    }

    @Test
    void pieceFilters() throws Exception {
        mvc.perform(get("/pieces/instrumentation/PIANO")).andExpect(status().isOk());
        assertTrue(service.findPiecesByInstrumentation(com.example.controllers.domain.Instrumentation.PIANO).stream()
                .allMatch(p -> p.getInstrumentation().name().equals("PIANO")));
        mvc.perform(post("/pieces/findByTitle").param("text", "nocturno")).andExpect(content().string(containsString("Nocturno Op. 9")));
    }

    // ---- 5.3: ficheros de configuración ----

    @Test
    void propertiesFilesAreRead() throws Exception {
        assertEquals(1, versionConfig.getVersion());
        assertEquals("Ver el perfil", emailConfig.getProfileLink());
        assertEquals("Compositor guardado: Satie.", messages.get("ok.composerSaved", "Satie"));
        mvc.perform(get("/")).andExpect(content().string(containsString(messages.get("welcome.index"))));
    }

    @Test
    void emailUsesEmailProperties() {
        Subscriber s = new Subscriber("abc", "Claude Debussy", "Ismael", "yo@example.com", LocalDate.now());
        Composer c = service.getComposer("Claude Debussy");
        assertEquals("Novedades de Claude Debussy", emailService.buildSubject(s, c));
        String html = emailService.buildHtml(s, c, false);
        assertTrue(html.contains("Hola Ismael"));
        assertTrue(html.contains("/unsubscribe/abc"));
        assertTrue(html.contains(emailConfig.getUnsubscribeLink()));
    }

    // ---- ampliación: castellano y valenciano ----

    // Cambia el idioma de la sesión con /lang/{idioma} y devuelve la sesión para las siguientes peticiones
    private MockHttpSession sessionIn(String language) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/lang/" + language).session(session).header("Referer", "http://localhost:80/composers"))
                .andExpect(redirectedUrl("/composers"));
        return session;
    }

    @Test
    void pageIsInSpanishByDefaultAndInValencianAfterChoosingIt() throws Exception {
        mvc.perform(get("/")).andExpect(content().string(containsString("Mis compositores favoritos 2.9")));
        MockHttpSession va = sessionIn("VA");
        mvc.perform(get("/").session(va))
                .andExpect(content().string(containsString("Els meus compositors preferits 2.9")))
                .andExpect(content().string(containsString("Benvingut a Els meus compositors preferits!")));
        mvc.perform(get("/pieces/instrumentation/ORCHESTRA").session(va)).andExpect(content().string(containsString("Obres per a orquestra")));
    }

    @Test
    void validationAndErrorMessagesInValencian() throws Exception {
        MockHttpSession va = sessionIn("VA");
        mvc.perform(post("/composers/new").session(va).param("name", "Algú"))
                .andExpect(content().string(containsString("La nacionalitat és obligatòria")));
        mvc.perform(get("/composer/Ningú").session(va)).andExpect(status().isNotFound())
                .andExpect(content().string(containsString("No existix el compositor &#39;Ningú&#39;")));
    }

    @Test
    void composerAndPieceRememberTheLanguageTheyWereAddedIn() throws Exception {
        MockHttpSession va = sessionIn("VA");
        mvc.perform(composerPost("/composers/new", "Vicent Martín i Soler", "1754-05-02", "1806-01-30").session(va)
                .param("biographyVa", "Compositor valencià d'òpera.")).andExpect(status().is3xxRedirection());
        Composer c = service.getComposer("Vicent Martín i Soler");
        assertEquals(Language.VA, c.getAddedInLanguage());
        assertEquals("Compositor valencià d'òpera.", c.getBiography(Language.VA));
        assertTrue(Files.readString(DIR.resolve("composers.csv"), StandardCharsets.UTF_8).contains(",VA,Compositor valencià d'òpera."));
        mvc.perform(piecePost("Una cosa rara", "Vicent Martín i Soler", "1786-11-17").session(va)).andExpect(status().is3xxRedirection());
        assertEquals(Language.VA, service.findPiecesOf("Vicent Martín i Soler").get(0).getAddedInLanguage());
        // en castellano se añade con ES
        mvc.perform(composerPost("/composers/new", "Joaquín Rodrigo", "1901-11-22", "1999-07-06")).andExpect(status().is3xxRedirection());
        assertEquals(Language.ES, service.getComposer("Joaquín Rodrigo").getAddedInLanguage());
    }

    @Test
    void biographyDependsOnTheLanguage() throws Exception {
        mvc.perform(get("/composer/Claude Debussy")).andExpect(content().string(containsString("Compositor francés, figura central")));
        mvc.perform(get("/composer/Claude Debussy").session(sessionIn("VA")))
                .andExpect(content().string(containsString("Compositor francés, figura central de l&#39;impressionisme musical.")));
    }

    @Test
    void subscriptionWithDto() throws Exception {
        mvc.perform(post("/composer/Claude Debussy/subscribe").param("username", "ismael").param("email", "Yo@Example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("message", messages.get("welcome.subscription", "Claude Debussy")));
        Subscriber s = subscriberService.findByComposer("Claude Debussy").get(0);
        assertEquals(LocalDate.now(), s.getSubscriptionDate());
        assertThrows(RuntimeException.class, () -> subscriberService.subscribe("Claude Debussy", new SubscriberDto("otro", "yo@example.com")));
    }
}
