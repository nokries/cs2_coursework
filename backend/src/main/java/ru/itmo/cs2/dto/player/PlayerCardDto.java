package ru.itmo.cs2.dto.player;

import java.util.List;

public record PlayerCardDto(Long playerId, String login, String nickname, TeamHistoryItemDto currentTeam,
                            List<TeamHistoryItemDto> history) {
}
