package com.vehiclecare.exception;

import org.springframework.http.HttpStatus;

public class StorageException extends ApiException {

    public StorageException(String message) {
        super(HttpStatus.BAD_GATEWAY, message);
    }

    public StorageException(String message, HttpStatus status) {
        super(status, message);
    }
}
