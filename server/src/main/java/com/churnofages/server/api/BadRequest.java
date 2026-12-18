package com.churnofages.server.api;

class BadRequest extends RuntimeException {

    BadRequest(String message) {
        super(message);
    }
}
