package ru.itmo.cs2.dto.stats;

public record PlayerTournamentStatsDto(Long tournamentId, String tournamentName, int gamesPlayed, int wins, int loses,
                                       int kills, int deaths, int assists) {
}
