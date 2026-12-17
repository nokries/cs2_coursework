package ru.itmo.cs2.dto.match;

public record MatchResultDto(Long matchResultId, Long matchId, Long winnerTeamId, Integer teamAScore,
                             Integer teamBScore, Integer durationMinutes, Long nextMatchId, Long championTeamId,
                             String tournamentStatus) {
}
