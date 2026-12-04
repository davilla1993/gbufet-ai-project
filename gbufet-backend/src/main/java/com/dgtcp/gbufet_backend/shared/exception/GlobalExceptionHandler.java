package com.dgtcp.gbufet_backend.shared.exception;
import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.shared.dto.ErrorResponse;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.workflow.TransitionNonHabiliteeException;

import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final RefusAuditRecorder refusAuditRecorder;

    public GlobalExceptionHandler(RefusAuditRecorder refusAuditRecorder) {
        this.refusAuditRecorder = refusAuditRecorder;
    }

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAuthorizationDeniedException(AuthorizationDeniedException ex, HttpServletRequest request) {
        refusAuditRecorder.accesRefuse(request);
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.ACCESS_DENIED)
                .status(HttpStatus.FORBIDDEN.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {
        // Les transitions refusées sont déjà tracées, avec le dossier, par TransitionAuditor.
        if (!(ex instanceof TransitionNonHabiliteeException)) {
            refusAuditRecorder.accesRefuse(request);
        }
        // Refus d'un @PreAuthorize : message générique. Refus métier levé par le code
        // (cloisonnement par direction, transition de circuit) : son message, déjà en français, est conservé.
        String message = ex instanceof AuthorizationDeniedException || ex.getMessage() == null
                ? ErrorMessages.ACCESS_DENIED
                : ex.getMessage();
        ErrorResponse error = ErrorResponse.builder()
                .message(message)
                .status(HttpStatus.FORBIDDEN.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationExceptions(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = error instanceof FieldError fe ? fe.getField() : error.getObjectName();
            errors.put(fieldName, error.getDefaultMessage());
        });
        return validationErrorResponse(errors, request);
    }

    // Validation des éléments d'une liste (@RequestBody List<@Valid XxxDTO>) — Spring 6.1+
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> {
            String prefix = result.getContainerIndex() != null ? "[" + result.getContainerIndex() + "]." : "";
            result.getResolvableErrors().forEach(error -> {
                String fieldName = error instanceof FieldError fe ? fe.getField() : result.getMethodParameter().getParameterName();
                errors.put(prefix + fieldName, error.getDefaultMessage());
            });
        });
        return validationErrorResponse(errors, request);
    }

    // Paramètre d'URL de mauvais type (ex. ?etat=XYZ pour une énumération) : erreur du client, pas du serveur.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return validationErrorResponse(Map.of(ex.getName(), ErrorMessages.INVALID_INPUT), request);
    }

    // Route inexistante : 404 (et non 500 « Unhandled exception » avec pile complète dans les logs).
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("Route inexistante : {} {}", request.getMethod(), request.getRequestURI());
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.RESOURCE_NOT_FOUND)
                .status(HttpStatus.NOT_FOUND.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    // Erreurs de requête du client (JSON mal formé, paramètre absent, méthode ou format non pris en charge) :
    // réponse 4xx, une ligne dans les logs, sans pile.
    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        return clientErrorResponse(HttpStatus.BAD_REQUEST, messageMetier(ex).orElse(ErrorMessages.REQUEST_MALFORMED), request);
    }

    /** Refus métier levé pendant la lecture du JSON (ex. montant décimal) : son message est destiné à l'utilisateur. */
    private static Optional<String> messageMetier(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof BusinessException) return Optional.of(t.getMessage());
        }
        return Optional.empty();
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return clientErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, ErrorMessages.METHOD_NOT_ALLOWED, request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return clientErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorMessages.UNSUPPORTED_MEDIA_TYPE, request);
    }

    private ResponseEntity<ErrorResponse> clientErrorResponse(HttpStatus status, String message, HttpServletRequest request) {
        log.warn("Requête refusée ({}) : {} {}", status.value(), request.getMethod(), request.getRequestURI());
        ErrorResponse error = ErrorResponse.builder()
                .message(message)
                .status(status.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, status);
    }

    // Le frontend n'affiche que "message" : on y reprend le détail des champs en erreur.
    private ResponseEntity<ErrorResponse> validationErrorResponse(Map<String, String> errors, HttpServletRequest request) {
        String detail = errors.entrySet().stream()
                .map(e -> e.getKey() + " : " + e.getValue())
                .collect(Collectors.joining(" ; "));
        ErrorResponse error = ErrorResponse.builder()
                .message(detail.isEmpty() ? ErrorMessages.VALIDATION_FAILED : ErrorMessages.VALIDATION_FAILED + " " + detail)
                .status(HttpStatus.BAD_REQUEST.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .errors(errors)
                .build();
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /** Envoi de fichier refusé avant d'atteindre le contrôleur (taille au-delà de la limite du serveur). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleEnvoiTropVolumineux(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return requeteInvalide(ErrorMessages.ENVOI_TROP_VOLUMINEUX, request);
    }

    /** Partie de formulaire manquante ou envoi multipart illisible. */
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<ErrorResponse> handleEnvoiIncomplet(Exception ex, HttpServletRequest request) {
        log.debug("Envoi multipart refusé sur {} : {}", request.getRequestURI(), ex.getMessage());
        return requeteInvalide(ErrorMessages.ENVOI_INCOMPLET, request);
    }

    private ResponseEntity<ErrorResponse> requeteInvalide(String message, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(message)
                .status(HttpStatus.BAD_REQUEST.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.NOT_FOUND.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    /** Verrou non obtenu (attente trop longue ou interblocage détecté par la base) : l'utilisateur peut réessayer. */
    @ExceptionHandler({PessimisticLockingFailureException.class, PessimisticLockException.class, LockTimeoutException.class})
    public ResponseEntity<ErrorResponse> handleLockFailure(Exception ex, HttpServletRequest request) {
        log.warn("Verrou non obtenu sur {} : {}", request.getRequestURI(), ex.getMessage());
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.DONNEE_EN_COURS_DE_TRAITEMENT)
                .status(HttpStatus.CONFLICT.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    /** Champs uniques dont le doublon reçoit un message précis (détail PostgreSQL « Key (colonne)=… »). */
    private static final Map<String, String> MESSAGES_DOUBLON = Map.of(
            "(email)", ErrorMessages.USER_EMAIL_EXISTS,
            "(username)", ErrorMessages.USER_USERNAME_EXISTS,
            "(matricule)", ErrorMessages.USER_MATRICULE_EXISTS);

    /**
     * Contrainte d'intégrité violée (doublon, clé étrangère) : 409. Un doublon (souvent un double envoi)
     * est journalisé sans pile d'appels ; le détail SQL reste dans les logs, jamais dans la réponse.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
        boolean doublon = cause.contains("duplicate key") || cause.contains("unique constraint");
        if (doublon) {
            log.warn("Doublon refusé sur {} {} : {}", request.getMethod(), request.getRequestURI(), cause);
        } else {
            log.error("Contrainte d'intégrité violée sur {} {} : {}", request.getMethod(), request.getRequestURI(), cause, ex);
        }
        String message = !doublon ? ErrorMessages.DONNEE_EN_CONFLIT
                : MESSAGES_DOUBLON.entrySet().stream()
                        .filter(e -> cause.contains("Key " + e.getKey()))
                        .map(Map.Entry::getValue)
                        .findFirst().orElse(ErrorMessages.DONNEE_EN_CONFLIT);
        ErrorResponse error = ErrorResponse.builder()
                .message(message)
                .status(HttpStatus.CONFLICT.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.CREDENTIALS_INVALID)
                .status(HttpStatus.UNAUTHORIZED.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.ACCOUNT_DISABLED)
                .status(HttpStatus.UNAUTHORIZED.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handleLocked(LockedException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.ACCOUNT_LOCKED)
                .status(HttpStatus.UNAUTHORIZED.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ErrorResponse> handleTooManyRequests(TooManyRequestsException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.TOO_MANY_REQUESTS);
    }

    @ExceptionHandler(GbufetException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(GbufetException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .message(ex.getMessage())
                .code(ex.getCode())
                .status(HttpStatus.BAD_REQUEST.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage(), ex);
        ErrorResponse error = ErrorResponse.builder()
                .message(ErrorMessages.INTERNAL_SERVER_ERROR)
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}


