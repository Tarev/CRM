package com.example.crm.security;

import com.example.crm.dto.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Map;

@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {
    private final ObjectMapper objectMapper;

    public SecurityErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        String path = request.getRequestURI();
        if (exception instanceof AuthenticationServiceException) {
            ApiError error = exception.getCause() instanceof DataAccessResourceFailureException
                    || exception.getCause() instanceof CannotCreateTransactionException
                    ? error(HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE",
                            "База данных временно недоступна.", path, "Повторите запрос позже.")
                    : error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                            "Проверка учётных данных не удалась.", path, "Обратитесь к администратору.");
            write(response, error);
            return;
        }
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"CRM\", charset=\"UTF-8\"");
        write(response, error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED",
                "Требуются действительные учётные данные.", path, "Проверьте логин и пароль."));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        write(response, forbidden(request.getRequestURI()));
    }

    public static ApiError forbidden(String path) {
        return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Недостаточно прав для этой операции.",
                path, "Проверьте права своей роли или обратитесь к администратору.");
    }

    private static ApiError error(HttpStatus status, String code, String message, String path, String suggestion) {
        return new ApiError(OffsetDateTime.now(), status.value(), code, message, path, suggestion, Map.of());
    }

    private void write(HttpServletResponse response, ApiError error) throws IOException {
        response.setStatus(error.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
