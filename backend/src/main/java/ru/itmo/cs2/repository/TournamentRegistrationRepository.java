package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.cs2.entity.TournamentRegistration;

import java.util.List;

public interface TournamentRegistrationRepository extends JpaRepository<TournamentRegistration, Long> {

    List<TournamentRegistration> findByTournament_TournamentIdOrderByTournamentRegistrationId(Long tournamentId);

    List<TournamentRegistration> findByTeam_TeamIdOrderByTournamentRegistrationIdDesc(Long teamId);


    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE tournament_registration SET status = 'rejected' WHERE team_id = :teamId "
            + "AND status IN ('applied', 'approved') "
            + "AND tournament_id IN (SELECT tournament_id FROM tournament WHERE status = 'planned')", nativeQuery = true)
    int rejectPlannedByTeam(@Param("teamId") Long teamId);
}
