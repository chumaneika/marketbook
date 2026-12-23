package org.magasbook.auth.dto.response;

public record TokenResponse(String token, String refreshToken) {
}
