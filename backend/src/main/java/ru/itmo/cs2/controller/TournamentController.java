package ru.itmo.cs2.controller;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.cs2.config.LiveUpdates;
import ru.itmo.cs2.dto.team.TeamRef;
import ru.itmo.cs2.dto.tournament.CreateTournamentRequest;
import ru.itmo.cs2.dto.tournament.MatchDto;
import ru.itmo.cs2.dto.tournament.RegistrationDto;
import ru.itmo.cs2.dto.tournament.TournamentDto;
import ru.itmo.cs2.dto.tournament.UpdateTournamentRequest;
import ru.itmo.cs2.service.TournamentService;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController {

    public record RegisterTeamRequest(Long teamId) {
    }

    private final TournamentService tournamentService;
    private final LiveUpdates live;

    public TournamentController(TournamentService tournamentService, LiveUpdates live) {
        this.tournamentService = tournamentService;
        this.live = live;
    }

    @GetMapping
    public List<TournamentDto> list(@RequestParam(required = false) String status) {
        return tournamentService.listTournaments(status);
    }

    @PostMapping
    public TournamentDto create(@RequestAttribute("login") String login, @RequestBody CreateTournamentRequest request) {
        return tournamentService.createTournament(login, request);
    }

    @GetMapping("/{id}")
    public TournamentDto get(@PathVariable Long id) {
        return tournamentService.getTournament(id);
    }

    @PutMapping("/{id}")
    public TournamentDto update(@RequestAttribute("login") String login, @PathVariable Long id,
                                @RequestBody UpdateTournamentRequest request) {
        TournamentDto dto = tournamentService.updateTournament(login, id, request);
        live.tournamentChanged("updated", id);
        return dto;
    }

    @GetMapping("/{id}/registrations")
    public List<RegistrationDto> registrations(@PathVariable Long id) {
        return tournamentService.listRegistrations(id);
    }

    @PostMapping("/{id}/registrations")
    public RegistrationDto register(@RequestAttribute("login") String login, @PathVariable Long id,
                                    @RequestBody RegisterTeamRequest request) {
        RegistrationDto dto = tournamentService.registerTeam(login, id, request.teamId());
        live.tournamentChanged("registration", id);
        return dto;
    }

    @DeleteMapping("/{id}/registrations/{teamId}")
    public java.util.Map<String, String> withdraw(@RequestAttribute("login") String login, @PathVariable Long id,
                                                  @PathVariable Long teamId) {
        tournamentService.withdrawTeam(login, id, teamId);
        live.tournamentChanged("registration", id);
        return java.util.Map.of("status", "ok");
    }

    @PostMapping("/{id}/start")
    public List<MatchDto> start(@RequestAttribute("login") String login, @PathVariable Long id) {
        List<MatchDto> matches = tournamentService.startTournament(login, id);
        live.tournamentChanged("started", id);
        return matches;
    }

    @GetMapping("/{id}/matches")
    public List<MatchDto> matches(@PathVariable Long id) {
        return tournamentService.listMatches(id);
    }


    @GetMapping("/{id}/remaining-teams")
    public List<TeamRef> remainingTeams(@PathVariable Long id) {
        return tournamentService.getRemainingTeams(id);
    }


    @GetMapping("/{id}/next-opponent")
    public ResponseEntity<TeamRef> nextOpponent(@PathVariable Long id, @RequestParam Long teamId) {
        return tournamentService.getNextOpponent(id, teamId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
