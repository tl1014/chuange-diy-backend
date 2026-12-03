package com.chuange.diy.backend.model.exception;

public enum AppError implements Error {
    ERROR101("Invalid request parameter", 101),
    ERROR102("Email is already in use", 102),
    ERROR103("Invalid login credentials", 103),
    ERROR105("Username is already in use", 105),
    ERROR106("Invalid username format", 106),

    ERROR310("Unauthorized or invalid token", 310),
    ERROR403("Insufficient privilege", 403),
    ERROR404("Not Found", 404),
    ERROR500("Something went wrong", 500),

    ERROR1001("Invalid request parameter", 1001),
    ERROR1002("Entity not found", 1002),
    ERROR1003("Data integrity constraint violated", 1003),
    ERROR1006("Phone number is not valid or not supported", 1006),
    ERROR1007("Password standard not met", 1007),
    ERROR1008("Email format is invalid", 1008),
    ERROR1009("Display name format or length is invalid", 1009),
    ERROR1010("Address format or length is invalid", 1010),
    ERROR1047("Failed due to concurrent modification. Please try again", 1047);

    private final String description;
    private final int code;

    AppError(String description, int code) {
        this.description = description;
        this.code = code;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public int getCode() {
        return code;
    }
}
