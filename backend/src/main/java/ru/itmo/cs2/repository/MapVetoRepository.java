package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.MapVeto;

import java.util.List;

public interface MapVetoRepository extends JpaRepository<MapVeto, Long> {

    List<MapVeto> findByMatch_MatchIdOrderByOrderNumber(Long matchId);
}
