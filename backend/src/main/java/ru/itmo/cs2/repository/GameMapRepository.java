package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.GameMap;

import java.util.List;

public interface GameMapRepository extends JpaRepository<GameMap, Long> {

    List<GameMap> findAllByOrderByGameMapId();
}
