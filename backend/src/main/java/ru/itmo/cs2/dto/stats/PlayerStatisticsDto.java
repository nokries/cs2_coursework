package ru.itmo.cs2.dto.stats;

import java.util.List;

public record PlayerStatisticsDto(Long playerId, String nickname, int gamesPlayed, int wins, int loses,
                                  double winRate, int kills, int deaths, int assists, double kdRatio,
                                  List<PlayerTournamentStatsDto> tournaments) {
}
