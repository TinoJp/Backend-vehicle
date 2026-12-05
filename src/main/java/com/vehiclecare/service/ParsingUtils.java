package com.vehiclecare.service;

import com.vehiclecare.exception.BadRequestException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.UUID;

final class ParsingUtils {

    private ParsingUtils() {
    }

    static UUID parseUuid(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required.");
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(fieldName + " is not a valid id.");
        }
    }

    static LocalDate parseDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required.");
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException(fieldName + " must use YYYY-MM-DD format.");
        }
    }

    static LocalDate parseOptionalDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parseDate(value, fieldName);
    }

    static LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Appointment time is required.");
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Appointment time must use HH:mm format.");
        }
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " cannot be blank.");
        }
        return value.trim();
    }
}
