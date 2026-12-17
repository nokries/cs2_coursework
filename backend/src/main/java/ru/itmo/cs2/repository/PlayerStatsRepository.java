package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.cs2.entity.PlayerStats;

import java.util.List;

public interface PlayerStatsRepository extends JpaRepository<PlayerStats, Long> {

    List<PlayerStats> findByPlayer_PlayerId(Long playerId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PlayerStats s set s.kills = s.kills + :kills, s.deaths = s.deaths + :deaths, "
            + "s.assists = s.assists + :assists "
            + "where s.player.playerId = :playerId and s.tournament.tournamentId = :tournamentId")
    int addKda(@Param("playerId") Long playerId,
               @Param("tournamentId") Long tournamentId,
               @Param("kills") int kills,
               @Param("deaths") int deaths,
               @Param("assists") int assists);
}
