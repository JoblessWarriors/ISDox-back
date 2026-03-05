package com.isdox.back.exception;

public class DossierNotFoundException extends ResourceNotFoundException {
    public DossierNotFoundException(String message) {
        super(message);
    }
}
