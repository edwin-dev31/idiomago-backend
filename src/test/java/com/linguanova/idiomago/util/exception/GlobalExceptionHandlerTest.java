package com.linguanova.idiomago.util.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleResourceNotFound_returns404() {
        ResponseEntity<ErrorResponse> res = handler.handleResourceNotFound(new ResourceNotFoundException("Not found"));
        assertEquals(HttpStatus.NOT_FOUND, res.getStatusCode());
        assertEquals("Not found", res.getBody().getMessage());
    }

    @Test
    void handleResourceDuplicate_returns409() {
        ResponseEntity<ErrorResponse> res = handler.handleResourceDuplicate(new DuplicateResourceException("Already exists"));
        assertEquals(HttpStatus.CONFLICT, res.getStatusCode());
        assertEquals("Already exists", res.getBody().getMessage());
    }

    @Test
    void handleUnauthorized_returns403ForUnauthorizedAndAccessDenied() {
        ResponseEntity<ErrorResponse> r1 = handler.handleUnauthorized(new UnauthorizedException("Forbidden action"));
        ResponseEntity<ErrorResponse> r2 = handler.handleUnauthorized(new AccessDeniedException("Denied"));

        assertEquals(HttpStatus.FORBIDDEN, r1.getStatusCode());
        assertEquals("Forbidden action", r1.getBody().getMessage());
        assertEquals(HttpStatus.FORBIDDEN, r2.getStatusCode());
    }

    @Test
    void handleBadCredentials_returns401WithGenericMessage() {
        ResponseEntity<ErrorResponse> res = handler.handleBadCredentials(new BadCredentialsException("raw"));
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
        assertEquals("Invalid email or password.", res.getBody().getMessage());
    }

    @Test
    void handleValidationExceptions_returns400WithFieldErrors() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "dto");
        bindingResult.addError(new FieldError("dto", "text", "Text is required"));
        bindingResult.addError(new FieldError("dto", "targetLang", "Target language is required"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(mock(MethodParameter.class), bindingResult);
        ResponseEntity<Map<String, Object>> res = handler.handleValidationExceptions(ex);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals("Text is required", res.getBody().get("message"));
        @SuppressWarnings("unchecked")
        Map<String, String> errors = (Map<String, String>) res.getBody().get("errors");
        assertEquals("Text is required", errors.get("text"));
        assertEquals("Target language is required", errors.get("targetLang"));
    }

    @Test
    void handleIllegalArgument_returns400() {
        ResponseEntity<ErrorResponse> res = handler.handleIllegalArgument(new IllegalArgumentException("Bad arg"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals("Bad arg", res.getBody().getMessage());
    }

    @Test
    void handleIllegalState_returns502() {
        ResponseEntity<ErrorResponse> res = handler.handleIllegalState(new IllegalStateException("Upstream down"));
        assertEquals(HttpStatus.BAD_GATEWAY, res.getStatusCode());
        assertEquals("Upstream down", res.getBody().getMessage());
    }

    @Test
    void handleDataIntegrityViolation_handlesSpecificAndGenericConstraints() {
        ResponseEntity<ErrorResponse> specific = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("constraint uq_user_word_language violated"));
        ResponseEntity<ErrorResponse> generic = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("other_constraint"));

        assertEquals(HttpStatus.CONFLICT, specific.getStatusCode());
        assertEquals("This word was already created by the user.", specific.getBody().getMessage());
        assertEquals(HttpStatus.CONFLICT, generic.getStatusCode());
        assertEquals("Duplicate entry: this resource already exists.", generic.getBody().getMessage());
    }
}
