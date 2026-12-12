package com.resolveiq.exception;

public class BusinessRuleException
        extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}