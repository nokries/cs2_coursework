package ru.itmo.cs2.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.cs2.dto.team.ApplyRequest;
import ru.itmo.cs2.dto.team.CreateTeamRequest;
import ru.itmo.cs2.dto.team.MemberDto;
import ru.itmo.cs2.dto.team.InviteRequest;
import ru.itmo.cs2.dto.team.TeamCardDto;
import ru.itmo.cs2.dto.team.TeamDto;
import ru.itmo.cs2.dto.team.TeamRequestDto;
import ru.itmo.cs2.dto.team.TransferCaptainRequest;
import ru.itmo.cs2.dto.team.UpdateTeamRequest;
import ru.itmo.cs2.config.LiveUpdates;
import ru.itmo.cs2.service.TeamRequestService;
import ru.itmo.cs2.service.TeamService;


@RestController
@RequestMapping("/api")
public class TeamController {

    private final TeamService teamService;
    private final TeamRequestService requestService;
    private final LiveUpdates live;

    public TeamController(TeamService teamService, TeamRequestService requestService, LiveUpdates live) {
        this.teamService = teamService;
        this.requestService = requestService;
        this.live = live;
    }

    @GetMapping("/teams")
    public List<TeamDto> list() {
        return teamService.listActiveTeams();
    }

    @PostMapping("/teams")
    public TeamDto create(@RequestAttribute("login") String login, @RequestBody CreateTeamRequest request) {
        TeamDto team = teamService.createTeam(login, request);
        live.teamsChanged();
        return team;
    }

    @GetMapping("/teams/{teamId}/card")
    public TeamCardDto card(@PathVariable Long teamId) {
        return teamService.getCard(teamId);
    }

    @GetMapping("/teams/{teamId}/members")
    public List<MemberDto> members(@PathVariable Long teamId) {
        return teamService.getRoster(teamId);
    }

    @PutMapping("/teams/my")
    public TeamDto update(@RequestAttribute("login") String login, @RequestBody UpdateTeamRequest request) {
        TeamDto team = teamService.updateTeam(login, request);
        live.teamsChanged();
        return team;
    }

    @DeleteMapping("/teams/my")
    public Map<String, String> disband(@RequestAttribute("login") String login) {
        teamService.disbandTeam(login);
        live.teamsChanged();
        return Map.of("message", "Команда расформирована");
    }

    @PostMapping("/teams/my/leave")
    public Map<String, String> leave(@RequestAttribute("login") String login) {
        teamService.leaveTeam(login);
        live.teamsChanged();
        return Map.of("message", "Вы покинули команду");
    }

    @DeleteMapping("/teams/my/members/{playerId}")
    public Map<String, String> removeMember(@RequestAttribute("login") String login, @PathVariable Long playerId) {
        teamService.removeMember(login, playerId);
        live.teamsChanged();
        return Map.of("message", "Игрок исключён из команды");
    }

    @PostMapping("/teams/my/captain")
    public TeamDto transferCaptain(@RequestAttribute("login") String login,
                                   @RequestBody TransferCaptainRequest request) {
        TeamDto team = teamService.transferCaptain(login, request);
        live.teamsChanged();
        return team;
    }


    @PostMapping("/teams/my/invitations")
    public TeamRequestDto invite(@RequestAttribute("login") String login, @RequestBody InviteRequest request) {
        TeamRequestDto dto = requestService.invite(login, request);
        live.teamsChanged();
        return dto;
    }

    @PostMapping("/teams/{teamId}/applications")
    public TeamRequestDto apply(@RequestAttribute("login") String login, @PathVariable Long teamId,
                                @RequestBody ApplyRequest request) {
        TeamRequestDto dto = requestService.apply(login, teamId, request);
        live.teamsChanged();
        return dto;
    }

    @GetMapping("/team-requests/mine")
    public List<TeamRequestDto> myRequests(@RequestAttribute("login") String login) {
        return requestService.listMine(login);
    }

    @PostMapping("/team-requests/{requestId}/accept")
    public TeamRequestDto accept(@RequestAttribute("login") String login, @PathVariable Long requestId) {
        TeamRequestDto dto = requestService.accept(login, requestId);
        live.teamsChanged();
        return dto;
    }

    @PostMapping("/team-requests/{requestId}/decline")
    public TeamRequestDto decline(@RequestAttribute("login") String login, @PathVariable Long requestId) {
        TeamRequestDto dto = requestService.decline(login, requestId);
        live.teamsChanged();
        return dto;
    }

    @PostMapping("/team-requests/{requestId}/cancel")
    public TeamRequestDto cancel(@RequestAttribute("login") String login, @PathVariable Long requestId) {
        TeamRequestDto dto = requestService.cancel(login, requestId);
        live.teamsChanged();
        return dto;
    }
}
