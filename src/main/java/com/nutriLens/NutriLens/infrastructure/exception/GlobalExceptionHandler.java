package com.nutriLens.NutriLens.infrastructure.exception;

import com.nutriLens.NutriLens.application.exception.Alredyexisting;
import com.nutriLens.NutriLens.application.exception.InvalidCredential;
import com.nutriLens.NutriLens.application.exception.NotFound;
import com.nutriLens.NutriLens.application.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(InvalidCredential.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredential() {
        return error(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
    }

    @ExceptionHandler(Alredyexisting.class)
    public ResponseEntity<Map<String, String>> handleConflict() {
        return error(HttpStatus.CONFLICT, "Este usuario ya está registrado");
    }

    @ExceptionHandler(NotFound.class)
    public ResponseEntity<Map<String, String>> handleNotFound() {
        return error(HttpStatus.NOT_FOUND, "Recurso no encontrado");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied() {
        return error(HttpStatus.FORBIDDEN, "Acceso denegado");
    }

    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<Map<String, String>> handleServiceUnavailable() {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpectedException(Exception ex) {
        log.error("Error al procesar la solicitud ({})", ex.getClass().getSimpleName());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        String message = knownStatus == null ? "Error al procesar la solicitud" : knownStatus.getReasonPhrase();
        return super.handleExceptionInternal(ex, Map.of("error", message), headers, status, request);
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
