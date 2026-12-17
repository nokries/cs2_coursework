package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.PlayerCurrentTeam;

import java.util.List;

public interface PlayerCurrentTeamRepository extends JpaRepository<PlayerCurrentTeam, Long> {

    List<PlayerCurrentTeam> findAllByOrderByNickname();
}
