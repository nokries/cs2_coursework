package ru.itmo.cs2.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.cs2.entity.Match;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByTournament_TournamentIdOrderByMatchId(Long tournamentId);

    List<Match> findByTeamA_TeamIdOrTeamB_TeamIdOrderByMatchIdDesc(Long teamAId, Long teamBId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Match m where m.matchId = :matchId")
    Optional<Match> findByIdForUpdate(@Param("matchId") Long matchId);
}
