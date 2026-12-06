package com.jobtracker.dto;

/** Returned after a successful register or login. Send the token as "Authorization: Bearer <token>". */
public record AuthResponse(String token, String tokenType, long expiresInMs, String name, String email) {

    public static AuthResponse of(String token, long expiresInMs, String name, String email) {
        return new AuthResponse(token, "Bearer", expiresInMs, name, email);
    }
}
