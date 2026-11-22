package com.example.controllers.controller;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.example.controllers.exception.ComposerNotFoundException;
import com.example.controllers.exception.CsvException;
import com.example.controllers.exception.CustomException;
import com.example.controllers.exception.DuplicateComposerException;
import com.example.controllers.exception.DuplicatePieceException;
import com.example.controllers.exception.InvalidFileException;
import com.example.controllers.exception.PieceNotFoundException;
import com.example.controllers.exception.SubscriberNotFoundException;

/**
 * Gestion global de errores. Recoge las excepciones que no se han capturado en los controladores
 * y muestra errorView con el mensaje, un enlace al inicio y (si tiene sentido) otro al formulario.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private String errorView(Model model, String txtErr, String formUrl, String formText) {
        model.addAttribute("txtErr", txtErr);
        model.addAttribute("formUrl", formUrl);
        model.addAttribute("formText", formText);
        return "errorView";
    }

    // Excepciones comunes (cualquier otra que no tenga su propio handler)
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleRuntimeException(RuntimeException ex, Model model) {
        return errorView(model, "Ha ocurrido un error: " + ex.getMessage(), null, null);
    }

    @ExceptionHandler(ComposerNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleComposerNotFound(ComposerNotFoundException ex, Model model) {
        return errorView(model, ex.getMessage(), "/composers", "Ver todos los compositores");
    }

    @ExceptionHandler(PieceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handlePieceNotFound(PieceNotFoundException ex, Model model) {
        return errorView(model, ex.getMessage(), "/pieces", "Ver todas las obras");
    }

    @ExceptionHandler(SubscriberNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleSubscriberNotFound(SubscriberNotFoundException ex, Model model) {
        return errorView(model, ex.getMessage(), null, null);
    }

    @ExceptionHandler(DuplicateComposerException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleDuplicateComposer(DuplicateComposerException ex, Model model) {
        return errorView(model, ex.getMessage(), "/composers/new", "Volver al formulario de compositor");
    }

    @ExceptionHandler(DuplicatePieceException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleDuplicatePiece(DuplicatePieceException ex, Model model) {
        return errorView(model, ex.getMessage(), "/pieces/new", "Volver al formulario de obra");
    }

    @ExceptionHandler(InvalidFileException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleInvalidFile(InvalidFileException ex, Model model) {
        return errorView(model, ex.getMessage(), null, null);
    }

    // Salta antes de llegar al controlador si la imagen pasa de spring.servlet.multipart.max-file-size
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String handleMaxUploadSize(MaxUploadSizeExceededException ex, Model model) {
        return errorView(model, "La imagen es demasiado grande (máximo 2 MB)", null, null);
    }

    @ExceptionHandler(CsvException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleCsv(CsvException ex, Model model) {
        return errorView(model, "Error con los datos: " + ex.getMessage(), null, null);
    }

    // CustomException es checked (hereda de Exception), por eso no la recoge el handler de RuntimeException
    @ExceptionHandler(CustomException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleCustom(CustomException ex, Model model) {
        return errorView(model, "Excepción personalizada: " + ex.getMessage(), null, null);
    }
}
