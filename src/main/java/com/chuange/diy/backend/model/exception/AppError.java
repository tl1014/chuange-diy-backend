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
    ERROR1047("Failed due to concurrent modification. Please try again", 1047),

    ERROR1101("Invalid image file or format", 1101),
    ERROR1102("Failed to save image to storage", 1102),

    ERROR1201("Category not found", 1201),
    ERROR1202("Category code already exists", 1202),
    ERROR1203("Category cannot be deleted because it has subcategories or products", 1203),
    ERROR1204("Invalid category hierarchy", 1204),

    ERROR1301("Product not found", 1301),
    ERROR1302("Product is unavailable", 1302),
    ERROR1303("Insufficient product stock", 1303),

    ERROR1401("Design items cannot be empty", 1401),
    ERROR1402("Failed to serialize design data", 1402),
    ERROR1403("Wrist size is out of supported range", 1403),
    ERROR1404("Design exceeds maximum allowed item count", 1404),
    ERROR1405("Total accessory length exceeds wrist limit", 1405),
    ERROR1406("Maximum saved designs limit reached", 1406),
    ERROR1407("Design not found", 1407),

    ERROR1501("Order not found", 1501),
    ERROR1502("Order has already been paid", 1502),
    ERROR1503("Current order status does not allow payment", 1503),
    ERROR1504("Paid order cannot be cancelled directly", 1504),
    ERROR1505("Payment gateway is not properly configured", 1505),
    ERROR1506("Failed to create payment checkout session", 1506),
    ERROR1507("Invalid payment webhook signature", 1507),
    ERROR1508("Unsupported payment provider", 1508),

    ERROR1601("Community post not found", 1601),
    ERROR1602("Community comment not found", 1602),
    ERROR1603("Post title or caption exceeds allowed length", 1603),
    ERROR1604("Comment content cannot be empty or exceed 500 characters", 1604);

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
