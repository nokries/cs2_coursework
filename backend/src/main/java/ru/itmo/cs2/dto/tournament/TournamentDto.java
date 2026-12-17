package ru.itmo.cs2.dto.tournament;

import java.time.LocalDate;

public record TournamentDto(Long tournamentId, String name, String description, String format, String status,
                            LocalDate startDate, LocalDate endDate, String creatorLogin,
                            Integer maxTeams) {
}
