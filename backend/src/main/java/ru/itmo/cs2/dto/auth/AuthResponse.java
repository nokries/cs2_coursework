package ru.itmo.cs2.dto.auth;

public record AuthResponse(String token, String login, String nickname) {
}
