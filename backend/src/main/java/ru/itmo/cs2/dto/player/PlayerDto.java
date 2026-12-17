package ru.itmo.cs2.dto.player;

public record PlayerDto(Long playerId, String login, String email, String name, String nickname, Integer age) {
}
