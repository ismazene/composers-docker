package com.example.controllers;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.controllers.exception.CsvException;
import com.example.controllers.model.Composer;
import com.example.controllers.model.Instrumentation;
import com.example.controllers.model.MusicalPiece;
import com.example.controllers.model.Subscriber;
import com.example.controllers.service.ComposerService;
import com.example.controllers.service.CsvUtils;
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
    @Autowired ComposerService manager;
    @Autowired SubscriberService subscriberService;
    @Autowired CsvUtils csv;

    @BeforeEach
    void freshSeed() throws IOException {
        Files.deleteIfExists(DIR.resolve("composers.csv"));
        Files.deleteIfExists(DIR.resolve("musicalPieces.csv"));
        Files.deleteIfExists(DIR.resolve("subscribers.csv"));
        manager.initData();
        subscriberService.initData();
    }

    private MockHttpServletRequestBuilder composerPost(String url, String stage, String name) {
        return post(url).param("stageName", stage).param("name", name).param("birthDate", "1900-01-01")
                .param("nationality", "Francesa").param("birthPlace", "Lyon");
    }

    @Test
    void seedCreatesCsvFiles() {
        assertTrue(Files.exists(DIR.resolve("composers.csv")));
        assertTrue(Files.exists(DIR.resolve("musicalPieces.csv")));
        assertTrue(manager.findAll().size() >= 10);
    }

    @Test
    void addComposerCopiesMissingName() throws Exception {
        mvc.perform(composerPost("/composers/new", "Satie", ""))
                .andExpect(status().is3xxRedirection());
        Composer c = manager.findByStageName("Satie");
        assertNotNull(c);
        assertEquals("Satie", c.getName());
        assertNull(c.getDeathDate());

        mvc.perform(composerPost("/composers/new", "", "Erik Satie2")).andExpect(status().is3xxRedirection());
        assertEquals("Erik Satie2", manager.findByStageName("Erik Satie2").getName());
    }

    @Test
    void bothNamesEmptyIsAValidationError() throws Exception {
        mvc.perform(composerPost("/composers/new", "", ""))
                .andExpect(status().isOk()).andExpect(view().name("composerFormView"))
                .andExpect(model().attributeHasFieldErrors("composer", "nameGiven"));
    }

    @Test
    void composerValidationErrors() throws Exception {
        mvc.perform(post("/composers/new").param("stageName", "X").param("birthDate", "2999-01-01")
                .param("deathDate", "no-es-fecha"))
                .andExpect(model().attributeHasFieldErrors("composer", "birthDate", "deathDate", "nationality", "birthPlace"));
        mvc.perform(composerPost("/composers/new", "Y", "Y").param("deathDate", "1850-01-01"))
                .andExpect(model().attributeHasFieldErrors("composer", "deathAfterBirth"));
        mvc.perform(composerPost("/composers/new", "Chopin/2", "x")).andExpect(model().attributeHasFieldErrors("composer", "stageName"));
        // duplicado: ahora lo detecta el servicio con una excepcion y se muestra errorView
        mvc.perform(composerPost("/composers/new", "Franz Liszt", "x"))
                .andExpect(view().name("errorView")).andExpect(model().attributeExists("txtErr", "formUrl"));
        // el HTML con errores lleva las clases CSS y los mensajes
        String html = mvc.perform(post("/composers/new").param("stageName", "Z").param("birthDate", "2999-01-01"))
                .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("is-invalid"));
        assertTrue(html.contains("no puede estar en el futuro"));
    }

    @Test
    void addPiece() throws Exception {
        int before = manager.findPiecesOf("Claude Debussy").size();
        mvc.perform(post("/pieces/new").param("title", "Arabesque").param("composerStageName", "Claude Debussy")
                .param("instrumentation", "PIANO").param("alternativeTitles", "Arabesque 1, ,Primera arabesca"))
                .andExpect(status().is3xxRedirection());
        List<MusicalPiece> pieces = manager.findPiecesOf("Claude Debussy");
        assertEquals(before + 1, pieces.size());
        MusicalPiece p = pieces.stream().filter(x -> x.getTitle().equals("Arabesque")).findFirst().orElseThrow();
        assertEquals(List.of("Arabesque 1", "Primera arabesca"), p.getAlternativeTitles());
        assertEquals(Instrumentation.PIANO, p.getInstrumentation());
    }

    @Test
    void pieceValidationErrors() throws Exception {
        mvc.perform(post("/pieces/new").param("title", " ").param("composerStageName", "Nadie").param("premiere", "2999-01-01"))
                .andExpect(model().attributeHasFieldErrors("piece", "title", "instrumentation", "composerStageName", "premiere"));
    }

    @Test
    void editPieceReassignsWithoutDuplicating() throws Exception {
        MusicalPiece p = manager.findPiecesOf("Franz Liszt").get(0);
        int total = manager.findAllPieces().size();
        mvc.perform(post("/pieces/" + p.getId() + "/edit").param("title", "Nuevo titulo")
                .param("composerStageName", "Franz Schubert").param("instrumentation", "OTHER"))
                .andExpect(status().is3xxRedirection());
        assertEquals(total, manager.findAllPieces().size());
        assertEquals("Franz Schubert", manager.findPiece(p.getId()).getComposerStageName());
        assertEquals("Nuevo titulo", manager.findPiece(p.getId()).getTitle());
        assertTrue(manager.findPiecesOf("Franz Liszt").stream().noneMatch(x -> x.getId() == p.getId()));
    }

    @Test
    void renamingStageNameKeepsPieces() throws Exception {
        int pieces = manager.findPiecesOf("Gustav Mahler").size();
        mvc.perform(composerPost("/composer/Gustav Mahler/edit", "Mahler", "Gustav Mahler"))
                .andExpect(status().is3xxRedirection());
        assertNull(manager.findByStageName("Gustav Mahler"));
        assertEquals(pieces, manager.findPiecesOf("Mahler").size());
        assertTrue(pieces > 0);
    }

    @Test
    void editFormIsPrefilled() throws Exception {
        mvc.perform(get("/composer/Franz Liszt/edit")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"1811-10-22\"")));
        MusicalPiece p = manager.findPiecesOf("Ludwig van Beethoven").stream()
                .filter(x -> x.getTitle().startsWith("Sonata")).findFirst().orElseThrow();
        mvc.perform(get("/pieces/" + p.getId() + "/edit")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Moonlight Sonata")));
    }

    @Test
    void deleteComposerCascadesAndDeletePiece() throws Exception {
        MusicalPiece one = manager.findPiecesOf("Hans Zimmer").get(0);
        mvc.perform(post("/pieces/" + one.getId() + "/delete")).andExpect(status().is3xxRedirection());
        assertNull(manager.findPiece(one.getId()));

        mvc.perform(post("/composer/Hans Zimmer/delete")).andExpect(status().is3xxRedirection());
        assertNull(manager.findByStageName("Hans Zimmer"));
        assertTrue(manager.findPiecesOf("Hans Zimmer").isEmpty());
        assertTrue(manager.findAllPieces().stream().noneMatch(p -> p.getComposerStageName().equals("Hans Zimmer")));
    }

    @Test
    void regexSearchIsPartialAndCaseInsensitive() throws Exception {
        assertEquals(List.of("Franz Liszt", "Franz Schubert"),
                manager.searchComposers("franz").stream().map(Composer::getStageName).toList());
        assertEquals(List.of("Franz Schubert", "Robert Schumann"),
                manager.searchComposers("SCHU").stream().map(Composer::getStageName).toList());
        mvc.perform(get("/search").param("name", "FRANZ")).andExpect(model().attribute("results", org.hamcrest.Matchers.hasSize(2)));
        // regex invalida: mensaje de error, no 500
        mvc.perform(get("/search").param("name", "(abc")).andExpect(status().isOk())
                .andExpect(model().attributeExists("error")).andExpect(model().attributeDoesNotExist("results"));
        mvc.perform(get("/pieces/search").param("title", "[")).andExpect(status().isOk()).andExpect(model().attributeExists("error"));
    }

    @Test
    void pieceSearchIncludesAlternativeTitles() throws Exception {
        List<String> found = manager.searchPieces("moonlight").stream().map(MusicalPiece::getTitle).toList();
        assertEquals(List.of("Sonata n.º 14 Claro de luna"), found);
        // "clair de lune" aparece en el titulo de Debussy y en un titulo alternativo de Beethoven
        assertEquals(2, manager.searchPieces("^clair").size());
    }

    @Test
    void allPiecesViewAndListComposers() throws Exception {
        mvc.perform(get("/pieces")).andExpect(status().isOk()).andExpect(view().name("allMusicalPiecesView"))
                .andExpect(model().attribute("pieces", org.hamcrest.Matchers.hasSize(manager.findAllPieces().size())));
        mvc.perform(get("/composers")).andExpect(view().name("listComposersView"));
    }

    @Test
    void extensionFlowRegistersPieceUnderNewComposer() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String redirect = mvc.perform(post("/pieces/new").session(session).param("title", "Gymnopédie n.º 1")
                .param("instrumentation", "PIANO").param("newComposer", "on").param("newComposerName", "Erik Satie"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertEquals("/composers/new?name=Erik%20Satie&pending=true", redirect);
        assertNull(manager.findByStageName("Erik Satie"));

        // el formulario sale rellenado y avisa de la obra pendiente
        mvc.perform(get(java.net.URI.create(redirect)).session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"Erik Satie\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Gymnop")));

        mvc.perform(composerPost("/composers/new", "Erik Satie", "Erik Satie").session(session))
                .andExpect(status().is3xxRedirection());
        assertEquals(1, manager.findPiecesOf("Erik Satie").size());
        assertEquals("Gymnopédie n.º 1", manager.findPiecesOf("Erik Satie").get(0).getTitle());
        assertNull(session.getAttribute("pendingPiece"));
    }

    @Test
    void extensionRejectsEmptyOrExistingNewComposerName() throws Exception {
        mvc.perform(post("/pieces/new").param("title", "T").param("instrumentation", "PIANO").param("newComposer", "on"))
                .andExpect(model().attributeHasFieldErrors("piece", "composerStageName"));
        mvc.perform(post("/pieces/new").param("title", "T").param("instrumentation", "PIANO")
                .param("newComposer", "on").param("newComposerName", "claude debussy"))
                .andExpect(model().attributeHasFieldErrors("piece", "composerStageName"));
    }

    @Test
    void csvRoundTripKeepsNullsCommasAndQuotes() {
        String bio = "Dijo: \"hola, mundo\"\nsegunda linea";
        manager.addComposer(new Composer("Raro, \"El\"", null, bio, LocalDate.of(1900, 5, 5), null, "X", "Y", null, null));
        MusicalPiece p = new MusicalPiece("Titulo, con \"comillas\"", "Raro, \"El\"", null, Instrumentation.STAGE,
                List.of("alt, uno", "alt dos"), null);
        manager.addPiece(p);

        Composer c = manager.findByStageName("Raro, \"El\"");
        assertNull(c.getName());
        assertEquals(bio, c.getBiography());
        assertNull(c.getDeathDate());
        assertNull(c.getDeathPlace());
        assertNull(c.getPhoto());
        MusicalPiece q = manager.findPiece(p.getId());
        assertEquals("Titulo, con \"comillas\"", q.getTitle());
        assertNull(q.getPremiere());
        assertNull(q.getLink());
        assertEquals(List.of("alt, uno", "alt dos"), q.getAlternativeTitles());
        assertEquals(Instrumentation.STAGE, q.getInstrumentation());
    }

    @Test
    void nonDateInCsvBecomesNull() throws IOException {
        Path f = DIR.resolve("composers.csv");
        Files.writeString(f, Files.readString(f) + "Test,Test,,1900-01-01,basura,Z,Z,,\n");
        assertNull(manager.findByStageName("Test").getDeathDate());
    }

    @Test
    void mainPagesRespond() throws Exception {
        for (String url : List.of("/", "/composers", "/pieces", "/search", "/pieces/search", "/composers/new", "/pieces/new", "/compare",
                "/composer/Franz Liszt"))
            mvc.perform(get(url)).andExpect(status().isOk());
        mvc.perform(get("/composer/Nadie")).andExpect(status().isNotFound());
    }

    // ---------- Unidad 4 ----------

    @Test
    void csvUtilsCrud() {
        String src = "prueba.csv";
        assertTrue(csv.createSource("id,nombre", src));
        assertFalse(csv.createSource("id,nombre", src)); // ya existe
        csv.create("1,uno", src);
        csv.create("2,\"dos, con coma\"", src);
        assertEquals(2, csv.read(src).length);
        assertEquals("2,\"dos, con coma\"", csv.readOne("2", src));
        csv.update("1", "1,UNO", src);
        assertEquals("1,UNO", csv.readOne("1", src));
        csv.delete("2", src);
        assertNull(csv.readOne("2", src));
        assertThrows(CsvException.class, () -> csv.delete("99", src));
        assertThrows(CsvException.class, () -> csv.read("no-existe.csv"));
    }

    @Test
    void duplicatePieceShowsErrorView() throws Exception {
        mvc.perform(post("/pieces/new").param("title", "requiem").param("composerStageName", "Wolfgang Amadeus Mozart")
                .param("instrumentation", "VOCAL"))
                .andExpect(view().name("errorView")).andExpect(model().attribute("formUrl", "/pieces/new"));
    }

    @Test
    void editErrorsRedirectWithCodeAndShowMessage() throws Exception {
        String url = mvc.perform(composerPost("/composer/Gustav Mahler/edit", "Franz Liszt", "x"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertEquals("/composer/Gustav%20Mahler/edit?err=1", url);
        // el formulario muestra el error arriba en rojo, con el mensaje de la excepcion (variable global)
        String html = mvc.perform(get(URI.create(url))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("alert-danger"));
        assertTrue(html.contains("Ya existe otro compositor con ese nombre artístico"));
        assertTrue(html.contains("&#39;Franz Liszt&#39;"));
        // la variable se resetea: si se recarga solo queda el texto del codigo
        String again = mvc.perform(get(URI.create(url))).andReturn().getResponse().getContentAsString();
        assertFalse(again.contains("&#39;Franz Liszt&#39;"));

        MusicalPiece p = manager.findPiecesOf("Gustav Mahler").get(0);
        String other = manager.findPiecesOf("Gustav Mahler").get(1).getTitle();
        mvc.perform(post("/pieces/" + p.getId() + "/edit").param("title", other).param("composerStageName", "Gustav Mahler")
                .param("instrumentation", "ORCHESTRA"))
                .andExpect(redirectedUrl("/pieces/" + p.getId() + "/edit?err=2"));
    }

    @Test
    void controllerAdviceHandlesExceptions() throws Exception {
        mvc.perform(get("/errorThrower")).andExpect(status().isInternalServerError()).andExpect(view().name("errorView"))
                .andExpect(model().attribute("txtErr", containsString("throwing an error")));
        mvc.perform(get("/customErrorThrower")).andExpect(status().isInternalServerError())
                .andExpect(model().attribute("txtErr", containsString("custom error")));
        mvc.perform(get("/composer/Nadie/edit")).andExpect(status().isNotFound()).andExpect(view().name("errorView"));
        mvc.perform(get("/pieces/9999/edit")).andExpect(status().isNotFound()).andExpect(view().name("errorView"));
        mvc.perform(get("/unsubscribe/token-falso")).andExpect(status().isNotFound());
    }

    private static MockMultipartFile image(String name, String type) {
        return new MockMultipartFile("imageFile", name, type, new byte[] { 1, 2, 3 });
    }

    @Test
    void uploadImageStoresAndServesIt() throws Exception {
        mvc.perform(multipart("/composer/Arvo Pärt/image").file(image("foto.png", "image/png")))
                .andExpect(status().is3xxRedirection());
        String stored = manager.findByStageName("Arvo Pärt").getImage();
        assertNotNull(stored);
        assertTrue(Files.exists(DIR.resolve("uploads").resolve(stored)));
        mvc.perform(get("/files/" + stored)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        mvc.perform(get("/composer/Arvo Pärt")).andExpect(content().string(containsString("/files/" + stored)));

        // al editar sin imagen nueva se conserva la que habia
        mvc.perform(composerPost("/composer/Arvo Pärt/edit", "Arvo Pärt", "Arvo Pärt")).andExpect(status().is3xxRedirection());
        assertEquals(stored, manager.findByStageName("Arvo Pärt").getImage());

        // un fichero que no es imagen lo recoge el ControllerAdvice
        mvc.perform(multipart("/composer/Arvo Pärt/image").file(image("virus.exe", "application/octet-stream")))
                .andExpect(status().isBadRequest()).andExpect(view().name("errorView"));
        // no se puede salir de la carpeta
        mvc.perform(get("/files/..%2Fcomposers.csv")).andExpect(status().is4xxClientError());
    }

    @Test
    void subscribeAndUnsubscribe() throws Exception {
        mvc.perform(get("/composer/Claude Debussy/subscribe")).andExpect(view().name("suscribirseAlCompositorView"));
        mvc.perform(post("/composer/Claude Debussy/subscribe").param("username", "ana").param("email", "ana@example.com"))
                .andExpect(status().is3xxRedirection());
        // email repetido en el mismo compositor -> error en el campo
        mvc.perform(post("/composer/Claude Debussy/subscribe").param("username", "otra").param("email", "ANA@example.com"))
                .andExpect(model().attributeHasFieldErrors("subscriber", "email"));
        mvc.perform(post("/composer/Claude Debussy/subscribe").param("username", "").param("email", "no-es-email"))
                .andExpect(model().attributeHasFieldErrors("subscriber", "username", "email"));
        List<Subscriber> subs = subscriberService.findByComposer("Claude Debussy");
        assertEquals(1, subs.size());

        // al renombrar el compositor la suscripcion le sigue
        mvc.perform(composerPost("/composer/Claude Debussy/edit", "Debussy", "Achille-Claude Debussy"))
                .andExpect(status().is3xxRedirection());
        assertEquals(1, subscriberService.findByComposer("Debussy").size());

        String token = subs.get(0).getToken();
        mvc.perform(get("/unsubscribe/" + token)).andExpect(view().name("anularSuscripcionAlCompositorView"))
                .andExpect(content().string(containsString("ana@example.com")));
        mvc.perform(post("/unsubscribe/" + token)).andExpect(redirectedUrl("/"));
        assertTrue(subscriberService.findByComposer("Debussy").isEmpty());
    }
}
