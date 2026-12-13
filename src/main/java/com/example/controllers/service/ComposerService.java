package com.example.controllers.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.example.controllers.config.MessagesConfig;
import com.example.controllers.config.VersionConfig;
import com.example.controllers.domain.Composer;
import com.example.controllers.domain.Instrumentation;
import com.example.controllers.domain.Language;
import com.example.controllers.domain.MusicalPiece;
import com.example.controllers.dto.ComposerDto;
import com.example.controllers.exception.ComposerNotFoundException;
import com.example.controllers.exception.DuplicateComposerException;
import com.example.controllers.exception.DuplicatePieceException;
import com.example.controllers.exception.PieceNotFoundException;
import com.example.controllers.exception.PremiereBeforeBirthException;
import com.example.controllers.repository.ComposerRepository;
import com.example.controllers.repository.MusicalPieceRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ComposerService {
    private static final Comparator<Composer> BY_STAGE_NAME = Comparator.comparing(Composer::getStageName, String.CASE_INSENSITIVE_ORDER);
    private static final Comparator<MusicalPiece> BY_TITLE = Comparator.comparing(MusicalPiece::getTitle, String.CASE_INSENSITIVE_ORDER);
    private static final int MAX_LIFESPAN = 100;

    private final ComposerRepository composerRepository;
    private final MusicalPieceRepository pieceRepository;
    private final VersionConfig versionConfig;
    private final MessagesConfig messages;

    public ComposerService(ComposerRepository composerRepository, MusicalPieceRepository pieceRepository,
            VersionConfig versionConfig, MessagesConfig messages) {
        this.composerRepository = composerRepository;
        this.pieceRepository = pieceRepository;
        this.versionConfig = versionConfig;
        this.messages = messages;
    }


    public List<Composer> findAll() {
        return composerRepository.findAll().stream().sorted(BY_STAGE_NAME).toList();
    }

    public Composer findByStageName(String stageName) {
        return stageName == null ? null : composerRepository.findById(stageName).orElse(null);
    }

    public Composer getComposer(String stageName) {
        return composerRepository.findById(stageName)
                .orElseThrow(() -> new ComposerNotFoundException(messages.get("error.composerNotFound", stageName)));
    }

    public List<Composer> searchByName(String text) {
        String t = text == null ? "" : text.trim().toLowerCase();
        log.info("Buscando compositores cuyo nombre contiene '{}'", t);
        return filterComposers(c -> Stream.of(c.getStageName(), c.getName())
                .anyMatch(n -> n != null && n.toLowerCase().contains(t)));
    }

    public List<Composer> findByNationality(String nationality) {
        log.info("Buscando compositores de nacionalidad {}", nationality);
        return filterComposers(c -> c.getNationality() != null && c.getNationality().equalsIgnoreCase(nationality));
    }

    public List<String> getNationalities() {
        return composerRepository.findAll().stream().map(Composer::getNationality).filter(Objects::nonNull)
                .distinct().sorted().toList();
    }

    public List<Composer> searchComposers(String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return filterComposers(c -> Stream.of(c.getStageName(), c.getName()).anyMatch(n -> n != null && p.matcher(n).find()));
    }

    private List<Composer> filterComposers(Predicate<Composer> filter) {
        return composerRepository.findBy(filter).stream().sorted(BY_STAGE_NAME).toList();
    }


    public Composer buildComposerFromDto(ComposerDto dto) {
        Composer c = new Composer();
        copyFromDto(dto, c);
        c.setRegistrationDate(LocalDate.now());
        c.setCreatedInVersion(versionConfig.getVersion());
        c.setAddedInLanguage(Language.current());
        return c;
    }

    private static void copyFromDto(ComposerDto dto, Composer c) {
        c.setName(dto.name() == null ? dto.stageName() : dto.name());
        c.setStageName(dto.stageName() == null ? dto.name() : dto.stageName());
        c.setBiography(Language.ES, dto.biography());
        c.setBiography(Language.VA, dto.biographyVa());
        c.setBirthDate(dto.birthDate());
        c.setDeathDate(dto.deathDate());
        c.setNationality(dto.nationality());
        c.setBirthPlace(dto.birthPlace());
        c.setDeathPlace(dto.deathPlace());
        c.setPhoto(dto.photo());
    }

    public Composer addComposer(ComposerDto dto) {
        Composer c = buildComposerFromDto(dto);
        if (composerRepository.existsById(c.getStageName())) {
            throw new DuplicateComposerException(messages.get("error.duplicateComposer", c.getStageName()));
        }
        warnIfTooOld(c);
        composerRepository.add(c);
        log.info("Compositor añadido: {} (versión {})", c.getStageName(), c.getCreatedInVersion());
        return c;
    }

    public Composer updateComposer(String originalStageName, ComposerDto dto, String newImage) {
        Composer old = getComposer(originalStageName);
        Composer updated = new Composer();
        copyFromDto(dto, updated);
        Composer other = findByStageName(updated.getStageName());
        if (other != null && !other.getStageName().equalsIgnoreCase(old.getStageName())) {
            throw new DuplicateComposerException(messages.get("error.duplicateComposer", updated.getStageName()));
        }
        updated.setImage(newImage != null ? newImage : old.getImage());
        updated.setRegistrationDate(old.getRegistrationDate());
        updated.setCreatedInVersion(old.getCreatedInVersion());
        updated.setAddedInLanguage(old.getAddedInLanguage());
        warnIfTooOld(updated);
        composerRepository.update(old.getStageName(), updated);
        findPiecesOf(old.getStageName()).forEach(p -> {
            p.setComposerStageName(updated.getStageName());
            pieceRepository.update(p.getId(), p);
        });
        log.info("Compositor actualizado: {}", updated.getStageName());
        return updated;
    }

    private void warnIfTooOld(Composer c) {
        if (c.getLifespan() > MAX_LIFESPAN) {
            log.warn("El compositor {} vive o vivió más de {} años ({} años)", c.getStageName(), MAX_LIFESPAN, c.getLifespan());
        }
    }

    public void setImage(String stageName, String image) {
        Composer c = getComposer(stageName);
        c.setImage(image);
        composerRepository.update(c.getStageName(), c);
        log.info("Imagen {} asignada a {}", image, c.getStageName());
    }

    public int deleteComposer(String stageName) {
        Composer c = getComposer(stageName);
        List<MusicalPiece> pieces = findPiecesOf(c.getStageName());
        pieces.forEach(p -> pieceRepository.deleteById(p.getId()));
        composerRepository.deleteById(c.getStageName());
        log.info("Compositor borrado: {} y sus {} obras", c.getStageName(), pieces.size());
        return pieces.size();
    }


    public List<MusicalPiece> findPiecesOf(String stageName) {
        return pieceRepository.findBy(p -> p.getComposerStageName().equalsIgnoreCase(stageName)).stream().sorted(BY_TITLE).toList();
    }

    public List<MusicalPiece> findAllPieces() {
        return findAll().stream().flatMap(c -> findPiecesOf(c.getStageName()).stream()).toList();
    }

    public List<MusicalPiece> findPiecesByInstrumentation(Instrumentation instrumentation) {
        log.info("Buscando obras con instrumentación {}", instrumentation);
        return findAllPieces().stream().filter(p -> p.getInstrumentation() == instrumentation).toList();
    }

    public List<MusicalPiece> searchPiecesByTitle(String text) {
        String t = text == null ? "" : text.trim().toLowerCase();
        log.info("Buscando obras cuyo título contiene '{}'", t);
        return findAllPieces().stream().filter(m -> Stream.concat(Stream.of(m.getTitle()), m.getAlternativeTitles().stream())
                .anyMatch(title -> title.toLowerCase().contains(t))).toList();
    }

    public List<MusicalPiece> searchPieces(String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return pieceRepository.findBy(m -> Stream.concat(Stream.of(m.getTitle()), m.getAlternativeTitles().stream())
                .anyMatch(t -> p.matcher(t).find())).stream().sorted(BY_TITLE).toList();
    }

    public MusicalPiece getPiece(int id) {
        return pieceRepository.findById(id).orElseThrow(() -> new PieceNotFoundException(messages.get("error.pieceNotFound", id)));
    }

    public MusicalPiece addPiece(MusicalPiece p) {
        checkPiece(p, -1);
        p.setId(pieceRepository.nextId());
        if (p.getRegistrationDate() == null) p.setRegistrationDate(LocalDate.now());
        p.setAddedInLanguage(Language.current());
        pieceRepository.add(p);
        log.info("Obra añadida: '{}' de {} (id {})", p.getTitle(), p.getComposerStageName(), p.getId());
        return p;
    }

    public MusicalPiece updatePiece(int id, MusicalPiece updated) {
        MusicalPiece old = getPiece(id);
        checkPiece(updated, id);
        updated.setId(id);
        updated.setAddedInLanguage(old.getAddedInLanguage());
        pieceRepository.update(id, updated);
        log.info("Obra actualizada: '{}' (id {})", updated.getTitle(), id);
        return updated;
    }

    private void checkPiece(MusicalPiece p, int id) {
        Composer c = getComposer(p.getComposerStageName());
        boolean repeated = findPiecesOf(c.getStageName()).stream()
                .anyMatch(o -> o.getId() != id && o.getTitle().equalsIgnoreCase(p.getTitle()));
        if (repeated) throw new DuplicatePieceException(messages.get("error.duplicatePiece", c.getStageName(), p.getTitle()));
        if (p.getPremiere() != null && c.getBirthDate() != null && p.getPremiere().isBefore(c.getBirthDate())) {
            throw new PremiereBeforeBirthException(messages.get("error.premiereBeforeBirth", p.getTitle(), p.getPremiere(),
                    c.getStageName(), c.getBirthDate()));
        }
        if (p.getPremiere() != null && c.getDeathDate() != null && p.getPremiere().isAfter(c.getDeathDate())) {
            log.warn("La obra '{}' se estrenó ({}) después de la muerte de {} ({})", p.getTitle(), p.getPremiere(),
                    c.getStageName(), c.getDeathDate());
        }
    }

    public boolean deletePiece(int id) {
        boolean deleted = pieceRepository.deleteById(id);
        if (deleted) log.info("Obra borrada: id {}", id);
        return deleted;
    }

    public int countComposers() {
        return composerRepository.count();
    }

    public int countPieces() {
        return pieceRepository.count();
    }
}
