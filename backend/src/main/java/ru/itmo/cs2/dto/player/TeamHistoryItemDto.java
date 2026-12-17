package ru.itmo.cs2.dto.player;

import java.time.OffsetDateTime;

public record TeamHistoryItemDto(Long teamId, String teamName, String teamTag, String role, boolean captain,
                                 OffsetDateTime joinTime, OffsetDateTime leaveTime) {
}
