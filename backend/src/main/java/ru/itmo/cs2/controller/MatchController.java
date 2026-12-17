package ru.itmo.cs2.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.cs2.config.LiveUpdates;
import ru.itmo.cs2.dto.match.MatchResultDto;
import ru.itmo.cs2.dto.match.RecordResultRequest;
import ru.itmo.cs2.dto.veto.VetoActionRequest;
import ru.itmo.cs2.dto.veto.VetoStateDto;
import ru.itmo.cs2.service.MatchService;
import ru.itmo.cs2.service.VetoService;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final VetoService vetoService;
    private final LiveUpdates live;

    public MatchController(MatchService matchService, VetoService vetoService, LiveUpdates live) {
        this.matchService = matchService;
        this.vetoService = vetoService;
        this.live = live;
    }

    @PostMapping("/{id}/result")
    public MatchResultDto recordResult(@RequestAttribute("login") String login, @PathVariable Long id,
                                       @RequestBody RecordResultRequest request) {
        MatchResultDto dto = matchService.recordResult(login, id, request);
        live.matchChanged("result", id);
        return dto;
    }

    @GetMapping("/{id}/result")
    public ResponseEntity<MatchResultDto> result(@PathVariable Long id) {
        return matchService.getResult(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}/veto")
    public VetoStateDto vetoState(@PathVariable Long id) {
        return vetoService.getState(id);
    }

    @PostMapping("/{id}/veto/join")
    public VetoStateDto vetoJoin(@RequestAttribute("login") String login, @PathVariable Long id) {
        VetoStateDto state = vetoService.join(login, id);
        live.veto(id, state);
        return state;
    }

    @PostMapping("/{id}/veto/actions")
    public VetoStateDto vetoAction(@RequestAttribute("login") String login, @PathVariable Long id,
                                   @RequestBody VetoActionRequest request) {
        VetoStateDto state = vetoService.performAction(login, id, request);
        live.veto(id, state);
        return state;
    }
}
