package ru.itmo.cs2.dto.team;

import java.time.OffsetDateTime;

public record MemberDto(Long playerId, String login, String nickname, String role, Boolean captain,
                        OffsetDateTime joinTime) {
}
