package ru.itmo.cs2.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.cs2.dto.player.ChangePasswordRequest;
import ru.itmo.cs2.dto.player.PlayerCardDto;
import ru.itmo.cs2.dto.player.PlayerDto;
import ru.itmo.cs2.dto.player.PlayerListItem;
import ru.itmo.cs2.dto.player.UpdateProfileRequest;
import ru.itmo.cs2.dto.stats.PlayerStatisticsDto;
import ru.itmo.cs2.service.PlayerService;
import ru.itmo.cs2.service.StatisticsService;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final PlayerService playerService;
    private final StatisticsService statisticsService;

    public PlayerController(PlayerService playerService, StatisticsService statisticsService) {
        this.playerService = playerService;
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public List<PlayerListItem> list() {
        return playerService.listPlayers();
    }

    @GetMapping("/me")
    public PlayerDto me(@RequestAttribute("login") String login) {
        return playerService.getProfile(login);
    }

    @PutMapping("/me")
    public PlayerDto updateMe(@RequestAttribute("login") String login, @RequestBody UpdateProfileRequest request) {
        return playerService.updateProfile(login, request);
    }

    @PutMapping("/me/password")
    public Map<String, String> changePassword(@RequestAttribute("login") String login,
                                              @RequestBody ChangePasswordRequest request) {
        playerService.changePassword(login, request);
        return Map.of("message", "Пароль изменён");
    }

    @GetMapping("/{playerId}/card")
    public PlayerCardDto card(@PathVariable Long playerId) {
        return statisticsService.getPlayerCard(playerId);
    }

    @GetMapping("/{playerId}/statistics")
    public PlayerStatisticsDto statistics(@PathVariable Long playerId) {
        return statisticsService.getPlayerStatistics(playerId);
    }
}
