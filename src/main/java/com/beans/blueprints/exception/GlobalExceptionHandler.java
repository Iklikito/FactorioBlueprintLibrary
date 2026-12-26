package com.beans.blueprints.exception;

import com.beans.blueprints.dto.ErrorResponse;
import com.beans.blueprints.i18n.Messages;
import com.beans.blueprints.logging.LogSafe;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One place that turns exceptions into clean JSON + the right status code, so controllers and
 * services just throw and never build error responses themselves. Texts come from
 * messages*.properties in the language of the request, and every handled error is logged.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Messages messages;

    public GlobalExceptionHandler(Messages messages) {
        this.messages = messages;
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return fromApi(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException ex) {
        return fromApi(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(ConflictException ex) {
        return fromApi(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
        return fromApi(HttpStatus.BAD_REQUEST, ex);
    }

    /** Safety net for races on UNIQUE constraints (two registrations with the same username at once). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException ex) {
        return build(HttpStatus.CONFLICT, messages.get("error.conflict.data"), null, ex);
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ErrorResponse> handleStorage(StorageException ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, messages.get("error.file.storage"), null, ex);
    }

    /** @Valid on a @RequestBody failed: report every offending field (texts are already localized). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.merge(fe.getField(), String.valueOf(fe.getDefaultMessage()), (a, b) -> a + "; " + b);
        }
        return build(HttpStatus.BAD_REQUEST, messages.get("error.validation"), errors, ex);
    }

    /** Malformed JSON, or an unknown enum value such as category "FOO" in the body. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, messages.get("error.body.unreadable"), null, ex);
    }

    /** E.g. ?category=FOO or /api/posts/abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST,
                messages.get("error.param.type", String.valueOf(ex.getValue()), ex.getName()), null, ex);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        return build(HttpStatus.BAD_REQUEST, messages.get("error.param.missing", ex.getParameterName()), null, ex);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingPart(MissingServletRequestPartException ex) {
        return build(HttpStatus.BAD_REQUEST, messages.get("error.part.missing", ex.getRequestPartName()), null, ex);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleTooLarge(MaxUploadSizeExceededException ex) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, messages.get("error.tooLarge"), null, ex);
    }

    /** Missing or wrong credentials (arrives here through SecurityErrorHandler). */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED, messages.get("error.unauthorized"), null, ex);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, messages.get("error.accessDenied"), null, ex);
    }

    /** The client went away mid-download (normal when seeking in a video): nothing to send. */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleClientGone() {
    }

    /** Everything else. Spring's own web exceptions (404, 405, 415...) already know their status. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            String english = springError.getBody().getDetail();
            String text = messages.getOrDefault("error.http." + status.value(),
                    english != null ? english : status.getReasonPhrase());
            return build(status, text, null, ex);
        }
        return build(HttpStatus.INTERNAL_SERVER_ERROR, messages.get("error.internal"), null, ex);
    }

    private ResponseEntity<ErrorResponse> fromApi(HttpStatus status, ApiException ex) {
        return build(status, messages.get(ex.getMessageKey(), ex.getArgs()), null, ex);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message,
                                                Map<String, String> fieldErrors, Throwable ex) {
        logHandled(status, ex);
        String reason = messages.getOrDefault("status." + status.value(), status.getReasonPhrase());
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), reason, message, fieldErrors);
        return ResponseEntity.status(status).body(body);
    }

    /**
     * Server errors get the full stack trace (and land in the error log). Client errors get one line
     * WITHOUT the exception message: those can echo request content, e.g. a JSON parse error.
     */
    private void logHandled(HttpStatus status, Throwable ex) {
        String what = ex instanceof ApiException api ? api.getMessageKey() : ex.getClass().getSimpleName();
        String where = describeRequest();
        if (status.is5xxServerError()) {
            log.error("{} -> {} {}", where, status.value(), what, ex);
        } else if (status == HttpStatus.UNAUTHORIZED || status == HttpStatus.FORBIDDEN) {
            log.warn("{} -> {} {}", where, status.value(), what);
        } else {
            log.info("{} -> {} {}", where, status.value(), what);
        }
    }

    private String describeRequest() {
        HttpServletRequest request = messages.currentRequest();
        return request == null ? "?" : request.getMethod() + " " + LogSafe.clean(request.getRequestURI());
    }
}
