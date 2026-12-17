package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.TournamentRules;

import java.util.Optional;

public interface TournamentRulesRepository extends JpaRepository<TournamentRules, Long> {

    Optional<TournamentRules> findByTournament_TournamentId(Long tournamentId);
}
