package ru.itmo.cs2.dto.tournament;

import java.time.OffsetDateTime;

public record MatchDto(Long matchId, Long tournamentId, String stage, OffsetDateTime scheduleTime, Integer bestOf,
                       Long teamAId, String teamAName, Long teamBId, String teamBName) {
}
