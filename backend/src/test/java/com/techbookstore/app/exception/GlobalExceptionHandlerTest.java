package com.techbookstore.app.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {
    @Test
    void classAndFieldValidationErrorsReturnBadRequestWithoutUnsafeCast() throws Exception {
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new ObjectError("request", "Start date must precede end date"));
        binding.addError(new FieldError("request", "title", "Title is required"));
        var parameter = new MethodParameter(getClass().getDeclaredMethod("endpoint", Object.class), 0);

        var response = new GlobalExceptionHandler().handleValidationExceptions(
            new MethodArgumentNotValidException(parameter, binding));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        var body = response.getBody();
        assertNotNull(body);
        assertEquals("VALIDATION_ERROR", body.getCode());
        assertEquals("Start date must precede end date", body.getFieldErrors().get("request"));
        assertEquals("Title is required", body.getFieldErrors().get("title"));
        assertNotNull(body.getTimestamp());
    }

    private void endpoint(Object request) {}
}
