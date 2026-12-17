package ru.itmo.cs2.dto.player;

public record PlayerListItem(Long playerId, String login, String nickname, Long teamId, String teamName,
                             String teamTag, String role, Boolean captain) {
}
