package com.chuange.diy.backend.model.exception;

import java.util.List;

public class ServiceExceptionResponse extends RuntimeException {

    private int httpCode;
    private transient ExceptionResponseBody exceptionResponseBody;

    @Override
    public Throwable fillInStackTrace() {
        return this;
    }

    public ServiceExceptionResponse() {
    }

    public ServiceExceptionResponse(String message, int code, int httpCode) {
        super(message);
        this.exceptionResponseBody = new ExceptionResponseBody(code, message);
        this.httpCode = httpCode;
    }

    public ServiceExceptionResponse(Error error, int httpCode) {
        this(error.getDescription(), error.getCode(), httpCode);
    }

    public ServiceExceptionResponse(Error error, int httpCode, List<Object> items) {
        super(error.getDescription());
        this.exceptionResponseBody = new ExceptionResponseBody(error.getCode(), error.getDescription(), items);
        this.httpCode = httpCode;
    }

    public ServiceExceptionResponse(Error error, int httpCode, String additionalMessage) {
        this(error.getDescription() + ". " + additionalMessage, error.getCode(), httpCode);
    }

    public ExceptionResponseBody getExceptionResponseBody() {
        return exceptionResponseBody;
    }

    public int getHttpCode() {
        return httpCode;
    }

    public void setHttpCode(int httpCode) {
        this.httpCode = httpCode;
    }

    public String getSummary() {
        return exceptionResponseBody != null ? exceptionResponseBody.getSummary() : "";
    }
}
