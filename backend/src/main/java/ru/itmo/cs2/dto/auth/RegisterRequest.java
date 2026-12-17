package ru.itmo.cs2.dto.auth;

public record RegisterRequest(String login, String password, String email, String nickname, String name, Integer age) {
}
