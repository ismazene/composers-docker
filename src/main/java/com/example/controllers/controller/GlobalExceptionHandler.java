package com.example.controllers.controller;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.example.controllers.config.MessagesConfig;
import com.example.controllers.exception.ComposerNotFoundException;
import com.example.controllers.exception.CsvException;
import com.example.controllers.exception.CustomException;
import com.example.controllers.exception.DuplicateComposerException;
import com.example.controllers.exception.DuplicatePieceException;
import com.example.controllers.exception.InvalidFileException;
import com.example.controllers.exception.PieceNotFoundException;
import com.example.controllers.exception.PremiereBeforeBirthException;
import com.example.controllers.exception.SubscriberNotFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {
    private final MessagesConfig messages;

    public GlobalExceptionHandler(MessagesConfig messages) {
        this.messages = messages;
    }

    private String errorView(Model model, Exception ex, String txtErr, String formUrl, String formText) {
        log.error("{}: {}", ex.getClass().getSimpleName(), ex.getMessage());
        model.addAttribute("txtErr", txtErr);
        model.addAttribute("formUrl", formUrl);
        model.addAttribute("formText", formText);
        return "errorView";
    }

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleRuntimeException(RuntimeException ex, Model model) {
        return errorView(model, ex, messages.get("error.unexpected", ex.getMessage()), null, null);
    }

    @ExceptionHandler(ComposerNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleComposerNotFound(ComposerNotFoundException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), "/composers", messages.get("error.link.allComposers"));
    }

    @ExceptionHandler(PieceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handlePieceNotFound(PieceNotFoundException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), "/pieces", messages.get("error.link.allPieces"));
    }

    @ExceptionHandler(SubscriberNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleSubscriberNotFound(SubscriberNotFoundException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), null, null);
    }

    @ExceptionHandler(DuplicateComposerException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleDuplicateComposer(DuplicateComposerException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), "/composers/new", messages.get("error.link.composerForm"));
    }

    @ExceptionHandler(DuplicatePieceException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleDuplicatePiece(DuplicatePieceException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), "/pieces/new", messages.get("error.link.pieceForm"));
    }

    @ExceptionHandler(PremiereBeforeBirthException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handlePremiereBeforeBirth(PremiereBeforeBirthException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), "/pieces/new", messages.get("error.link.pieceForm"));
    }

    @ExceptionHandler(InvalidFileException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleInvalidFile(InvalidFileException ex, Model model) {
        return errorView(model, ex, ex.getMessage(), null, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String handleMaxUploadSize(MaxUploadSizeExceededException ex, Model model) {
        return errorView(model, ex, messages.get("error.fileTooBig"), null, null);
    }

    @ExceptionHandler(CsvException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleCsv(CsvException ex, Model model) {
        return errorView(model, ex, messages.get("error.csv", ex.getMessage()), null, null);
    }

    @ExceptionHandler(CustomException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleCustom(CustomException ex, Model model) {
        return errorView(model, ex, messages.get("error.custom", ex.getMessage()), null, null);
    }
}
