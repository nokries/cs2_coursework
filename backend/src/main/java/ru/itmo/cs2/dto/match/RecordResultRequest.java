package ru.itmo.cs2.dto.match;

import java.util.List;

public record RecordResultRequest(Long winnerTeamId, Integer teamAScore, Integer teamBScore,
                                  Integer durationMinutes, List<PlayerKda> players) {

    public record PlayerKda(Long playerId, Integer kills, Integer deaths, Integer assists) {
    }
}
