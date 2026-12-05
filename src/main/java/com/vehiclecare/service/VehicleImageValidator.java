package com.vehiclecare.service;

import com.vehiclecare.exception.BadRequestException;

import java.util.Base64;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates and normalizes the optional vehicle image field.
 *
 * <p>The project has no external object storage, so the frontend sends the image
 * as a base64 data URL. The declared MIME type is checked against the actual
 * file signature and the decoded payload is capped at 3 MB, matching the
 * frontend limit. Regular URLs are passed through unchanged.</p>
 */
public final class VehicleImageValidator {

    /** Maximum decoded image size, matching the frontend upload limit. */
    public static final int MAX_IMAGE_BYTES = 3 * 1024 * 1024;

    /**
     * Maximum length of a data URL. A 3 MB payload becomes roughly 4.2 million
     * base64 characters, so this leaves headroom for the prefix.
     */
    public static final int MAX_DATA_URL_LENGTH = 5_000_000;

    private static final int MAX_URL_LENGTH = 2048;

    private static final Pattern DATA_URL = Pattern.compile(
            "^data:(image/[a-zA-Z0-9.+-]+);base64,(.*)$", Pattern.DOTALL);

    private VehicleImageValidator() {
    }

    /**
     * Returns a normalized value for persistence: {@code null} when no image was
     * supplied, the unchanged URL for link-based images, or a validated base64
     * data URL.
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }

        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > MAX_DATA_URL_LENGTH) {
            throw tooLarge();
        }

        if (!value.regionMatches(true, 0, "data:", 0, 5)) {
            if (value.length() > MAX_URL_LENGTH) {
                throw new BadRequestException(
                        "Image URL must be at most " + MAX_URL_LENGTH + " characters.");
            }
            return value;
        }

        Matcher matcher = DATA_URL.matcher(value);
        if (!matcher.matches()) {
            throw new BadRequestException(
                    "Vehicle image must be a PNG, JPEG, WebP or GIF data URL.");
        }

        String declaredType = normalizeMimeType(matcher.group(1));
        String base64 = matcher.group(2);
        if (base64.isEmpty()) {
            throw new BadRequestException("Vehicle image data is empty.");
        }
        if (base64.chars().anyMatch(Character::isWhitespace)) {
            throw new BadRequestException("Vehicle image data must be valid base64.");
        }

        // Reject oversized payloads before allocating the decoded array.
        long estimatedBytes = ((long) base64.length() * 3) / 4;
        if (estimatedBytes > MAX_IMAGE_BYTES) {
            throw tooLarge();
        }

        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Vehicle image data must be valid base64.");
        }

        if (decoded.length == 0) {
            throw new BadRequestException("Vehicle image data is empty.");
        }
        if (decoded.length > MAX_IMAGE_BYTES) {
            throw tooLarge();
        }

        String detectedType = detectImageType(decoded);
        if (detectedType == null) {
            throw new BadRequestException(
                    "Vehicle image must be a PNG, JPEG, WebP or GIF image.");
        }
        if (!detectedType.equals(declaredType)) {
            throw new BadRequestException(
                    "Vehicle image type does not match its contents.");
        }

        return "data:" + detectedType + ";base64," + base64;
    }

    private static BadRequestException tooLarge() {
        return new BadRequestException(
                "Vehicle image is too large. The maximum size is 3 MB.");
    }

    private static String normalizeMimeType(String mimeType) {
        String lower = mimeType.toLowerCase(Locale.ROOT);
        return lower.equals("image/jpg") ? "image/jpeg" : lower;
    }

    private static String detectImageType(byte[] data) {
        if (data.length >= 8
                && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G'
                && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A) {
            return "image/png";
        }
        if (data.length >= 3
                && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (data.length >= 6
                && data[0] == 'G' && data[1] == 'I' && data[2] == 'F'
                && data[3] == '8' && (data[4] == '7' || data[4] == '9')
                && data[5] == 'a') {
            return "image/gif";
        }
        if (data.length >= 12
                && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
