package com.example.url.persistence;

public class DuplicateCodeException extends RuntimeException {
    public DuplicateCodeException(String code) {
        super("code already exists: " + code);
    }
}
