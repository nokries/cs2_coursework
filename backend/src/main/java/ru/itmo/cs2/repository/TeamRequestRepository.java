package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.cs2.entity.TeamRequest;

import java.util.List;
import java.util.Optional;

public interface TeamRequestRepository extends JpaRepository<TeamRequest, Long> {

    Optional<TeamRequest> findByTeam_TeamIdAndPlayer_PlayerIdAndStatus(Long teamId, Long playerId, String status);

    List<TeamRequest> findTop50ByPlayer_PlayerIdOrderByCreationTimeDesc(Long playerId);

    List<TeamRequest> findTop50ByTeam_TeamIdOrderByCreationTimeDesc(Long teamId);

    long countByPlayer_PlayerIdAndKindAndStatus(Long playerId, String kind, String status);


    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE team_request SET status = 'cancelled', resolve_time = NOW() "
            + "WHERE player_id = :playerId AND status = 'pending' AND team_request_id <> :keepId", nativeQuery = true)
    int cancelPendingOfPlayerExcept(@Param("playerId") Long playerId, @Param("keepId") Long keepRequestId);


    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE team_request SET status = 'cancelled', resolve_time = NOW() "
            + "WHERE team_id = :teamId AND status = 'pending'", nativeQuery = true)
    int cancelPendingOfTeam(@Param("teamId") Long teamId);


    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE team_request SET status = 'cancelled', resolve_time = NOW() "
            + "WHERE team_id = :teamId AND status = 'pending' AND team_request_id <> :keepId", nativeQuery = true)
    int cancelPendingOfTeamExcept(@Param("teamId") Long teamId, @Param("keepId") Long keepRequestId);
}
