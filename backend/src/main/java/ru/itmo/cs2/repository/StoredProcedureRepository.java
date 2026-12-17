package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.entity.Tournament;

import java.time.OffsetDateTime;
import java.util.List;


@Transactional
public interface StoredProcedureRepository extends Repository<Tournament, Long> {

    @Query(value = "SELECT register_team_for_tournament(CAST(:tournamentId AS BIGINT), CAST(:teamId AS BIGINT))",
            nativeQuery = true)
    Long registerTeamForTournament(@Param("tournamentId") Long tournamentId,
                                   @Param("teamId") Long teamId);

    @Query(value = "SELECT CAST(withdraw_team_from_tournament(CAST(:tournamentId AS BIGINT), CAST(:teamId AS BIGINT)) AS TEXT)",
            nativeQuery = true)
    String withdrawTeamFromTournament(@Param("tournamentId") Long tournamentId, @Param("teamId") Long teamId);


    @Query(value = "SELECT generate_tournament_bracket(CAST(:tournamentId AS BIGINT))", nativeQuery = true)
    Integer generateTournamentBracket(@Param("tournamentId") Long tournamentId);



    @Query(value = "SELECT next_match_id, champion_team_id FROM create_next_match_if_possible("
            + "CAST(:matchId AS BIGINT), CAST(:winnerTeamId AS BIGINT))", nativeQuery = true)
    List<Object[]> createNextMatchIfPossible(@Param("matchId") Long matchId,
                                             @Param("winnerTeamId") Long winnerTeamId);


    @Query(value = "SELECT team_id, team_name FROM get_remaining_teams(CAST(:tournamentId AS BIGINT))",
            nativeQuery = true)
    List<Object[]> getRemainingTeams(@Param("tournamentId") Long tournamentId);


    @Query(value = "SELECT get_next_opponent(CAST(:tournamentId AS BIGINT), CAST(:winnerTeamId AS BIGINT))",
            nativeQuery = true)
    Long getNextOpponent(@Param("tournamentId") Long tournamentId,
                         @Param("winnerTeamId") Long winnerTeamId);
}
