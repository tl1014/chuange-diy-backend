package com.chuange.diy.backend.model.exception;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExceptionResponseBody {
    private int code;
    private String message;
    private List<Object> items;
    private static final String SERVICE = "chuange-diy";

    public String getService() {
        return SERVICE;
    }

    public ExceptionResponseBody() {
    }

    public ExceptionResponseBody(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public ExceptionResponseBody(int code, String message, List<Object> items) {
        this.code = code;
        this.message = message;
        this.items = items;
    }

    public List<Object> getItems() {
        return items;
    }

    public void setItems(List<Object> items) {
        this.items = items;
    }

    @JsonIgnore
    public String getSummary() {
        return "Code: " + code + " Message: " + message;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
