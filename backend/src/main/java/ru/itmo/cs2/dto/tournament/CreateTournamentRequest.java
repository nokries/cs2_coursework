package ru.itmo.cs2.dto.tournament;

import java.time.LocalDate;

public record CreateTournamentRequest(String name, String description, String format, LocalDate startDate,
                                      Integer minPlayersInTeam, Integer maxPlayersInTeam, Integer maxTeams,
                                      String vetoType, String additionalRules) {
}
