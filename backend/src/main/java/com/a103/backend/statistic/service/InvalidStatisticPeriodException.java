package com.a103.backend.statistic.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class InvalidStatisticPeriodException extends ResponseStatusException {

    public InvalidStatisticPeriodException() {
        super(HttpStatus.BAD_REQUEST, "Invalid period");
    }

    public InvalidStatisticPeriodException(String reason) {
        super(HttpStatus.BAD_REQUEST, reason);
    }
}
