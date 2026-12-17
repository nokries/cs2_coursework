package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.Team;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {

    List<Team> findByActiveTrueOrderByName();

    boolean existsByName(String name);

    boolean existsByTag(String tag);
}
