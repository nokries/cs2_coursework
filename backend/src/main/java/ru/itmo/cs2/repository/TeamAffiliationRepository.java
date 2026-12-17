package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.cs2.entity.TeamAffiliation;

import java.util.List;
import java.util.Optional;

public interface TeamAffiliationRepository extends JpaRepository<TeamAffiliation, Long> {

    List<TeamAffiliation> findByTeam_TeamIdAndLeaveTimeIsNull(Long teamId);

    Optional<TeamAffiliation> findByPlayer_PlayerIdAndLeaveTimeIsNull(Long playerId);

    List<TeamAffiliation> findByPlayer_PlayerIdOrderByJoinTimeDesc(Long playerId);

    Optional<TeamAffiliation> findByTeam_TeamIdAndCaptainTrueAndLeaveTimeIsNull(Long teamId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE team_affiliation SET leave_time = NOW() WHERE team_id = :teamId AND leave_time IS NULL",
            nativeQuery = true)
    int leaveAll(@Param("teamId") Long teamId);


    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE team_affiliation SET leave_time = NOW() WHERE team_affiliation_id = :id AND leave_time IS NULL",
            nativeQuery = true)
    int leave(@Param("id") Long affiliationId);
}
