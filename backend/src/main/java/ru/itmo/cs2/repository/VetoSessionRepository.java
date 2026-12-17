package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.VetoSession;

import java.util.Optional;

public interface VetoSessionRepository extends JpaRepository<VetoSession, Long> {

    Optional<VetoSession> findByMatch_MatchId(Long matchId);
}
