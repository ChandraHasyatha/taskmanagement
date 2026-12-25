
package com.growfin.taskmanager.exception;

import com.growfin.taskmanager.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.core.MethodParameter;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI("/api/users/10");
    }

    @Test
    void shouldReturn404_whenResourceIsNotFound() {

        ResourceNotFoundException exception =
                new ResourceNotFoundException("User", 10);

        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(exception, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
        assertEquals("User not found with id 10",
                response.getBody().message());
        assertEquals("/api/users/10", response.getBody().path());
    }

    @Test
    void shouldReturn401_forInvalidLoginCredentials() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidCredentials(
                new com.growfin.taskmanager.service.AuthService.InvalidCredentialsException(), request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid email or password", response.getBody().message());
    }

    @Test
    void shouldReturn422_forIdempotencyPayloadMismatch() {
        ResponseEntity<ErrorResponse> response = handler.handleIdempotencyMismatch(
                new IdempotencyPayloadMismatchException(), request);
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertTrue(response.getBody().message().contains("different request body"));
    }

    @Test
    void shouldReturn403_forNonAdministrator() {
        ResponseEntity<ErrorResponse> response = handler.handleForbidden(new ForbiddenAccessException(), request);
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void shouldReturn409_whenDuplicateResourceOccurs() {

        DuplicateResourceException exception =
                new DuplicateResourceException("Email already exists");

        ResponseEntity<ErrorResponse> response =
                handler.handleDuplicate(exception, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().status());
        assertEquals("Email already exists",
                response.getBody().message());
    }

    @Test
    void shouldReturn409_whenBusinessRuleIsViolated() {

        BusinessRuleException exception =
                new BusinessRuleException("User has active tasks");

        ResponseEntity<ErrorResponse> response =
                handler.handleBusinessRule(exception, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().status());
        assertEquals("User has active tasks",
                response.getBody().message());
    }

    @Test
    void shouldReturn409_whenDatabaseConstraintIsViolated() {

        RuntimeException cause =
                new RuntimeException("Duplicate email");

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation", cause);

        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrity(exception, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().status());

        assertEquals(
                "Request conflicts with existing data (duplicate or invalid reference)",
                response.getBody().message()
        );
    }

    @Test
    void shouldReturn400_whenValidationFails() throws Exception {

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "userRequest");

        bindingResult.addError(
                new FieldError(
                        "userRequest",
                        "name",
                        "",
                        false,
                        null,
                        null,
                        "Name is required"
                )
        );

        Method method = DummyController.class.getMethod("dummy");
        MethodParameter parameter = new MethodParameter(method, -1);

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(
                        parameter, bindingResult);

        ResponseEntity<ErrorResponse> response =
                handler.handleValidation(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Validation failed",
                response.getBody().message());

        assertEquals(
                "Name is required",
                response.getBody().fieldErrors().get("name")
        );
    }

    @Test
    void shouldReturn400_whenRequestBodyIsMalformed() {

        HttpMessageNotReadableException exception =
                new HttpMessageNotReadableException(
                        "Malformed JSON", (org.springframework.http.HttpInputMessage) null);

        ResponseEntity<ErrorResponse> response =
                handler.handleUnreadable(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().status());

        assertTrue(response.getBody().message().contains(
                "Request body is missing or malformed"
        ));
    }

    @Test
    void shouldReturn400_whenParameterTypeIsInvalid() {

        MethodArgumentTypeMismatchException exception =
                new MethodArgumentTypeMismatchException(
                        "abc",
                        Integer.class,
                        "id",
                        null,
                        new IllegalArgumentException("Invalid ID")
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleTypeMismatch(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());

        assertEquals(
                "Invalid value 'abc' for parameter 'id'",
                response.getBody().message()
        );
    }

    @Test
    void shouldReturn500_whenUnexpectedExceptionOccurs() {

        Exception exception =
                new Exception("Unexpected failure");

        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpected(exception, request);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertEquals(
                "An unexpected error occurred",
                response.getBody().message()
        );
    }

    @Test
    void shouldIncludeRequestPath_whenBuildingErrorResponse() {

        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(
                        new ResourceNotFoundException("Task", 20),
                        request
                );

        assertEquals("/api/users/10", response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    static class DummyController {
        public void dummy() {
        }
    }
}
