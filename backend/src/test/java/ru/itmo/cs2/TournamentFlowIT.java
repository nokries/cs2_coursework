package ru.itmo.cs2;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import ru.itmo.cs2.dto.match.MatchResultDto;
import ru.itmo.cs2.dto.match.RecordResultRequest;
import ru.itmo.cs2.dto.stats.PlayerStatisticsDto;
import ru.itmo.cs2.dto.team.TeamRef;
import ru.itmo.cs2.dto.tournament.MatchDto;
import ru.itmo.cs2.dto.tournament.TournamentDto;
import ru.itmo.cs2.dto.veto.VetoActionRequest;
import ru.itmo.cs2.dto.veto.VetoStateDto;
import ru.itmo.cs2.exception.BusinessException;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.InvalidRequestException;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.service.MatchService;
import ru.itmo.cs2.service.StatisticsService;
import ru.itmo.cs2.service.TournamentService;
import ru.itmo.cs2.service.VetoService;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Сквозной сценарий этапа 3: от подачи заявок до чемпиона турнира.
 * Требует запущенную БД, созданную скриптами sql/init (docker compose up). Перед каждым тестом
 * тестовые данные пересоздаются скриптом 02-insert_test_data.sql.
 */
@SpringBootTest
class TournamentFlowIT {

    @Autowired DataSource dataSource;
    @Autowired TournamentService tournamentService;
    @Autowired MatchService matchService;
    @Autowired VetoService vetoService;
    @Autowired StatisticsService statisticsService;
    @Autowired PlayerRepository playerRepository;

    @BeforeEach
    void resetData() throws Exception {
        try (Connection c = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(c, new FileSystemResource("../sql/init/02-insert_test_data.sql"));
        }
    }

    @Test
    void fullTournamentFlow() {
        // UC-8: заявки капитанов команд 3 и 4 (команды 1 и 2 уже поданы тестовыми данными)
        assertThat(tournamentService.registerTeam("panther_igl", 1L, 3L).status()).isEqualTo("approved");
        assertThat(tournamentService.registerTeam("shark_igl", 1L, 4L).status()).isEqualTo("approved");

        // повторная заявка и заявка не капитаном отклоняются
        assertThatThrownBy(() -> tournamentService.registerTeam("shark_igl", 1L, 4L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already exists");
        assertThatThrownBy(() -> tournamentService.registerTeam("fox_awp", 1L, 1L))
                .isInstanceOf(ForbiddenException.class);

        // UC-9: запускать может только организатор; функция БД создаёт матчи первого раунда
        assertThatThrownBy(() -> tournamentService.startTournament("ash_igl", 1L))
                .isInstanceOf(ForbiddenException.class);
        List<MatchDto> round1 = tournamentService.startTournament("organizer", 1L);
        assertThat(round1).hasSize(2).allMatch(m -> "round_1".equals(m.stage()));
        assertThat(tournamentService.getTournament(1L).status()).isEqualTo("active");
        assertThat(tournamentService.getRemainingTeams(1L)).hasSize(4);

        // UC-10: вето первого матча (команда 1 против команды 2), BO1
        MatchDto first = round1.get(0);
        vetoService.join("ash_igl", first.matchId());
        VetoStateDto state = vetoService.join("blaze_igl", first.matchId());
        assertThat(state.status()).isEqualTo("active");
        assertThat(state.currentTurn()).isEqualTo("A");

        // ход вне очереди отклоняется
        assertThatThrownBy(() -> vetoService.performAction("blaze_igl", first.matchId(),
                new VetoActionRequest("Mirage", null))).isInstanceOf(ForbiddenException.class);

        String[] captains = {"ash_igl", "blaze_igl"};
        List<String> maps = state.availableMaps();
        for (int i = 0; i < state.totalSteps(); i++) {
            state = vetoService.performAction(captains[i % 2], first.matchId(), new VetoActionRequest(maps.get(i), null));
        }
        assertThat(state.status()).isEqualTo("completed");
        assertThat(state.finalMaps()).hasSize(1);
        assertThat(vetoService.getState(first.matchId()).actions()).hasSize(state.totalSteps() + 1);

        // UC-11: результаты полуфиналов
        long ash = playerRepository.findByUser_Login("ash_igl").orElseThrow().getPlayerId();
        MatchDto second = round1.get(1);
        MatchResultDto r1 = matchService.recordResult("organizer", first.matchId(),
                new RecordResultRequest(first.teamAId(), 13, 9, 55,
                        List.of(new RecordResultRequest.PlayerKda(ash, 20, 12, 5))));
        assertThat(r1.nextMatchId()).isNotNull();
        assertThat(r1.championTeamId()).isNull();

        assertThatThrownBy(() -> matchService.recordResult("ash_igl", second.matchId(),
                new RecordResultRequest(second.teamBId(), 7, 13, 48, null))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> matchService.recordResult("organizer", second.matchId(),
                new RecordResultRequest(second.teamBId(), 2, 3, 48, null))).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> matchService.recordResult("organizer", second.matchId(),
                new RecordResultRequest(second.teamBId(), 12, 12, 48, null))).isInstanceOf(InvalidRequestException.class);
        MatchResultDto r2 = matchService.recordResult("organizer", second.matchId(),
                new RecordResultRequest(second.teamBId(), 7, 13, 48, null));
        assertThat(r2.nextMatchId()).isEqualTo(r1.nextMatchId()); // второй победитель занял место соперника

        // финал: победитель - команда 1; турнир завершается, определяется чемпион
        MatchDto finalMatch = tournamentService.listMatches(1L).stream()
                .filter(m -> !"round_1".equals(m.stage())).findFirst().orElseThrow();
        MatchResultDto fin = matchService.recordResult("organizer", finalMatch.matchId(),
                new RecordResultRequest(first.teamAId(), 16, 13, 62, null));
        assertThat(fin.championTeamId()).isEqualTo(first.teamAId());
        assertThat(fin.tournamentStatus()).isEqualTo("finished");
        TournamentDto t = tournamentService.getTournament(1L);
        assertThat(t.status()).isEqualTo("finished");
        assertThat(t.endDate()).isNotNull();

        // UC-12: статистика капитана победившей команды - 2 матча, 2 победы, K/D/A из первого матча
        PlayerStatisticsDto stats = statisticsService.getPlayerStatistics(ash);
        assertThat(stats.gamesPlayed()).isEqualTo(2);
        assertThat(stats.wins()).isEqualTo(2);
        assertThat(stats.kills()).isEqualTo(20);
        assertThat(stats.deaths()).isEqualTo(12);
        assertThat(stats.winRate()).isEqualTo(100.0);
    }

    @Test
    void nextOpponentIsTakenFromDatabaseFunction() {
        // get_next_opponent возвращает невыбывшую команду, отличную от переданной
        assertThat(tournamentService.getNextOpponent(1L, 1L)).map(TeamRef::teamId).contains(2L);
    }
}
