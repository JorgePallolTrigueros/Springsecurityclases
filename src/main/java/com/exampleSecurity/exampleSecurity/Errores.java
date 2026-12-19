package com.exampleSecurity.exampleSecurity;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class Errores {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> solicitud(ResponseStatusException ex) {
        String razon = ex.getReason();
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error",
                razon == null ? "Solicitud no válida." : razon));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflicto() {
        return ResponseEntity.status(409).body(Map.of("error",
                "Comprueba si ya existe un registro con ese nombre o si todavía está en uso."));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class})
    ResponseEntity<?> datosInvalidos() {
        return ResponseEntity.badRequest().body(Map.of("error", "Comprueba los datos enviados."));
    }
}
