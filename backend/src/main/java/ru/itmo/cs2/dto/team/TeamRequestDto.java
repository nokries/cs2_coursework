package ru.itmo.cs2.dto.team;

import java.time.OffsetDateTime;

public record TeamRequestDto(Long requestId, String kind, String status, String direction,
                             Long teamId, String teamName, String teamTag,
                             Long playerId, String playerLogin, String playerNickname,
                             String role, String message, OffsetDateTime creationTime, OffsetDateTime resolveTime) {
}
