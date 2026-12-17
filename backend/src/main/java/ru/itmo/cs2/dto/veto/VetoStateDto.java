package ru.itmo.cs2.dto.veto;

import java.time.OffsetDateTime;
import java.util.List;

public record VetoStateDto(Long matchId, String status, String currentTurn, String currentPhase, int phaseNumber,
                           int totalSteps, TeamInfo teamA, TeamInfo teamB, OffsetDateTime startTime,
                           OffsetDateTime endTime, List<ActionInfo> actions, List<String> availableMaps,
                           List<String> finalMaps) {

    public record TeamInfo(Long teamId, String teamName, boolean joined) {
    }

    public record ActionInfo(int orderNumber, String actionType, String team, String mapName, String side) {
    }
}
