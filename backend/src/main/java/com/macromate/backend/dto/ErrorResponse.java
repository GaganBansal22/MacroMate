package com.macromate.backend.dto;

import lombok.Getter;

import java.time.Instant;

// This is the single, consistent JSON shape for every error the API returns.
// A client (frontend or API consumer) can always expect this structure.
//
// Example response body for a 400:
// {
//   "status": 400,
//   "message": "Email already in use",
//   "timestamp": "2026-12-14T18:00:00Z"
// }
@Getter
public class ErrorResponse {

    private final int status;
    private final String message;
    private final Instant timestamp;

    // We set the timestamp automatically here — callers only need to supply
    // the status code and message.
    public ErrorResponse(int status, String message) {
        this.status = status;
        this.message = message;
        this.timestamp = Instant.now();
    }
}
