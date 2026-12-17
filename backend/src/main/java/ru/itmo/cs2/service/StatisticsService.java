package ru.itmo.cs2.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.player.PlayerCardDto;
import ru.itmo.cs2.dto.player.TeamHistoryItemDto;
import ru.itmo.cs2.dto.stats.PlayerStatisticsDto;
import ru.itmo.cs2.dto.stats.PlayerTournamentStatsDto;
import ru.itmo.cs2.entity.Player;
import ru.itmo.cs2.entity.PlayerStats;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.entity.TeamAffiliation;
import ru.itmo.cs2.repository.PlayerStatsRepository;
import ru.itmo.cs2.repository.TeamAffiliationRepository;

import java.util.List;


@Service
public class StatisticsService {

    private final PlayerRepository playerRepository;
    private final PlayerStatsRepository statsRepository;
    private final TeamAffiliationRepository affiliationRepository;

    public StatisticsService(PlayerRepository playerRepository, PlayerStatsRepository statsRepository,
                             TeamAffiliationRepository affiliationRepository) {
        this.affiliationRepository = affiliationRepository;
        this.playerRepository = playerRepository;
        this.statsRepository = statsRepository;
    }

    @Transactional(readOnly = true)
    public PlayerStatisticsDto getPlayerStatistics(Long playerId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Игрок не найден"));

        List<PlayerStats> rows = statsRepository.findByPlayer_PlayerId(playerId);
        List<PlayerTournamentStatsDto> perTournament = rows.stream()
                .map(s -> new PlayerTournamentStatsDto(s.getTournament().getTournamentId(),
                        s.getTournament().getName(), s.getTotalGamesPlayed(), s.getWins(), s.getLoses(),
                        s.getKills(), s.getDeaths(), s.getAssists()))
                .toList();

        int games = rows.stream().mapToInt(PlayerStats::getTotalGamesPlayed).sum();
        int wins = rows.stream().mapToInt(PlayerStats::getWins).sum();
        int loses = rows.stream().mapToInt(PlayerStats::getLoses).sum();
        int kills = rows.stream().mapToInt(PlayerStats::getKills).sum();
        int deaths = rows.stream().mapToInt(PlayerStats::getDeaths).sum();
        int assists = rows.stream().mapToInt(PlayerStats::getAssists).sum();

        double winRate = games > 0 ? round2(wins * 100.0 / games) : 0.0;
        double kd = deaths > 0 ? round2((double) kills / deaths) : kills;
        return new PlayerStatisticsDto(playerId, player.getNickname(), games, wins, loses, winRate, kills, deaths,
                assists, kd, perTournament);
    }


    @Transactional(readOnly = true)
    public PlayerCardDto getPlayerCard(Long playerId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Игрок не найден"));
        List<TeamHistoryItemDto> all = affiliationRepository.findByPlayer_PlayerIdOrderByJoinTimeDesc(playerId).stream()
                .map(this::toItem).toList();
        TeamHistoryItemDto current = all.stream().filter(i -> i.leaveTime() == null).findFirst().orElse(null);
        List<TeamHistoryItemDto> history = all.stream().filter(i -> i.leaveTime() != null).toList();
        return new PlayerCardDto(playerId, player.getUser().getLogin(), player.getNickname(), current, history);
    }

    private TeamHistoryItemDto toItem(TeamAffiliation a) {
        return new TeamHistoryItemDto(a.getTeam().getTeamId(), a.getTeam().getName(), a.getTeam().getTag(),
                a.getRole(), Boolean.TRUE.equals(a.getCaptain()), a.getJoinTime(), a.getLeaveTime());
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
