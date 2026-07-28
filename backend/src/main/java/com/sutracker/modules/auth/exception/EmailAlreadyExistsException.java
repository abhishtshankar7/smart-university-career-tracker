package com.sutracker.modules.auth.exception;

import com.sutracker.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class EmailAlreadyExistsException extends ApiException {

    public EmailAlreadyExistsException(String email) {
        super(HttpStatus.CONFLICT, "An account with email " + email + " already exists");
    }
}
