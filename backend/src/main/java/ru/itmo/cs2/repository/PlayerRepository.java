package ru.itmo.cs2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.cs2.entity.Player;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    Optional<Player> findByUser_Login(String login);

    boolean existsByNickname(String nickname);
}
