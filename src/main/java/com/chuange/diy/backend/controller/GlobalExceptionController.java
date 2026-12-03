package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.exception.AppError;
import com.chuange.diy.backend.model.exception.ExceptionResponseBody;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1003;
import static com.chuange.diy.backend.model.exception.AppError.ERROR101;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1047;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;
import static com.chuange.diy.backend.model.exception.AppError.ERROR403;
import static com.chuange.diy.backend.model.exception.AppError.ERROR404;
import static com.chuange.diy.backend.model.exception.AppError.ERROR500;

@RestControllerAdvice
public class GlobalExceptionController {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionController.class);

    @ExceptionHandler(ServiceExceptionResponse.class)
    public ResponseEntity<ExceptionResponseBody> handleServiceException(
            HttpServletRequest request,
            ServiceExceptionResponse e) {
        HttpStatus status = HttpStatus.resolve(e.getHttpCode());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        ExceptionResponseBody body = e.getExceptionResponseBody();
        if (body == null) {
            body = new ExceptionResponseBody(ERROR500.getCode(), ERROR500.getDescription());
        }
        logger.warn("Service exception on {} {}: {}", request.getMethod(), request.getRequestURI(), body.getSummary());
        LogHelper.logResponse(logger, body);
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ExceptionResponseBody> handleConcurrencyFailure(
            HttpServletRequest request,
            ConcurrencyFailureException e) {
        ExceptionResponseBody res = new ExceptionResponseBody(ERROR1047.getCode(), ERROR1047.getDescription());
        logger.warn("Concurrency failure on {} {}: {}", request.getMethod(), request.getRequestURI(), res.getSummary());
        LogHelper.logResponse(logger, res);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(res);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionResponseBody> handleDataIntegrityViolation(
            HttpServletRequest request,
            DataIntegrityViolationException e) {
        ExceptionResponseBody res = new ExceptionResponseBody(ERROR1003.getCode(), ERROR1003.getDescription());
        logger.warn("Data integrity violation on {} {}: {}", request.getMethod(), request.getRequestURI(), res.getSummary());
        LogHelper.logResponse(logger, res);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(res);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<ExceptionResponseBody> handleBadRequest(
            HttpServletRequest request,
            Exception e) {
        ExceptionResponseBody res = new ExceptionResponseBody(ERROR101.getCode(), ERROR101.getDescription());
        logger.warn("Invalid request on {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        LogHelper.logResponse(logger, res);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(res);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ExceptionResponseBody> handleNoResourceFound(
            HttpServletRequest request,
            NoResourceFoundException e) {
        ExceptionResponseBody res = new ExceptionResponseBody(ERROR404.getCode(), ERROR404.getDescription());
        logger.warn("Resource not found on {} {}", request.getMethod(), request.getRequestURI());
        LogHelper.logResponse(logger, res);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(res);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ExceptionResponseBody> handleResponseStatusException(
            HttpServletRequest request,
            ResponseStatusException e) {
        int statusCode = e.getStatusCode().value();
        AppError mapped = switch (statusCode) {
            case 401 -> ERROR310;
            case 403 -> ERROR403;
            case 404 -> ERROR404;
            case 409 -> ERROR1003;
            case 400 -> ERROR101;
            default -> ERROR500;
        };
        String message = (e.getReason() != null && !e.getReason().isBlank())
                ? e.getReason()
                : mapped.getDescription();
        ExceptionResponseBody res = new ExceptionResponseBody(mapped.getCode(), message);
        logger.warn("ResponseStatusException on {} {}: {}", request.getMethod(), request.getRequestURI(), res.getSummary());
        LogHelper.logResponse(logger, res);
        return ResponseEntity.status(e.getStatusCode()).body(res);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionResponseBody> handleUnexpectedException(
            HttpServletRequest request,
            Exception e) {
        ExceptionResponseBody res = new ExceptionResponseBody(ERROR500.getCode(), ERROR500.getDescription());
        logger.error("Unexpected exception on {} {}", request.getMethod(), request.getRequestURI(), e);
        LogHelper.logResponse(logger, res);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(res);
    }
}
