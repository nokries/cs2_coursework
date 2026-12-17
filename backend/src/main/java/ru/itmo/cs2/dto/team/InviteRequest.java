package ru.itmo.cs2.dto.team;

public record InviteRequest(Long playerId, String playerLogin, String role, String message) {
}
