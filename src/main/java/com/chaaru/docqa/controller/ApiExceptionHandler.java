package com.chaaru.docqa.controller;

import com.chaaru.docqa.dto.Dtos;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Dtos.ErrorResponse notFound(NoSuchElementException e) {
        return new Dtos.ErrorResponse("not_found", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Dtos.ErrorResponse badRequest(IllegalArgumentException e) {
        return new Dtos.ErrorResponse("bad_request", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Dtos.ErrorResponse validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return new Dtos.ErrorResponse("validation_failed", message);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public Dtos.ErrorResponse tooLarge(MaxUploadSizeExceededException e) {
        return new Dtos.ErrorResponse("file_too_large", "File is larger than the 10 MB upload limit.");
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public Dtos.ErrorResponse upstream(IllegalStateException e) {
        return new Dtos.ErrorResponse("ai_provider_error", e.getMessage());
    }
}
