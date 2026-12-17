package ru.itmo.cs2.config;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import ru.itmo.cs2.dto.veto.VetoStateDto;

@Component
public class LiveUpdates {

    public record Event(String type, Long tournamentId, Long matchId) {
    }

    private final SimpMessagingTemplate messaging;

    public LiveUpdates(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    public void veto(Long matchId, VetoStateDto state) {
        messaging.convertAndSend("/topic/veto/" + matchId, state);
    }

    public void tournamentChanged(String type, Long tournamentId) {
        messaging.convertAndSend("/topic/updates", new Event(type, tournamentId, null));
    }

    public void teamsChanged() {
        messaging.convertAndSend("/topic/updates", new Event("teams", null, null));
    }

    public void matchChanged(String type, Long matchId) {
        messaging.convertAndSend("/topic/updates", new Event(type, null, matchId));
    }
}
