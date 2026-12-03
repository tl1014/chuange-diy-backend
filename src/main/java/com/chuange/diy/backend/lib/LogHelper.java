package com.chuange.diy.backend.lib;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.MDC;

import java.util.UUID;

public class LogHelper {

    public static final String REQ_ID = "reqID";
    private static final String RES_PREFIX = "Response: {}";
    private static final String FAIL_LOG_RES = "Failed to serialize response for logging";

    public static final ObjectMapper MAPPER = new ObjectMapper();

    static {
        MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        MAPPER.registerModule(new JavaTimeModule());
        MAPPER.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private LogHelper() {
    }

    public static String getReqID() {
        return MDC.get(REQ_ID);
    }

    public static String createMDCReqID() {
        String id = UUID.randomUUID().toString();
        MDC.put(REQ_ID, "[" + id + "]");
        return id;
    }

    public static String logRequest(Logger logger, String actionDesc) {
        String reqId = createMDCReqID();
        logger.info("Received {} request", actionDesc == null ? "" : actionDesc);
        return reqId;
    }

    public static String logRequest(Logger logger, Object req, String actionDesc) {
        String reqId = createMDCReqID();
        String desc = actionDesc == null ? "" : actionDesc;
        String payload = getJsonSilent(logger, req);
        logger.info("Received {} request: {}", desc, payload);
        return reqId;
    }

    public static String logRequest(Logger logger, HttpServletRequest servletRequest) {
        StringBuilder sb = new StringBuilder(servletRequest.getMethod())
                .append(" ")
                .append(servletRequest.getRequestURI());
        if (servletRequest.getQueryString() != null) {
            sb.append("?").append(servletRequest.getQueryString());
        }
        return logRequest(logger, sb.toString());
    }

    public static void logResponse(Logger logger, Object res) {
        try {
            logger.info(RES_PREFIX, MAPPER.writeValueAsString(res));
        } catch (JsonProcessingException ex) {
            logger.error(FAIL_LOG_RES, ex);
        } finally {
            MDC.clear();
        }
    }

    public static void logResponse(Logger logger) {
        logResponse(logger, "omitted");
    }

    public static String getJsonSilent(Logger logger, Object o) {
        try {
            return MAPPER.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            logger.error("Failed to serialize object for logging: {}", o == null ? "null" : o.getClass().getSimpleName());
            return String.valueOf(o);
        }
    }
}
