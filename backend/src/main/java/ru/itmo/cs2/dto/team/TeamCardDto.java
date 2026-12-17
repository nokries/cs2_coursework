package ru.itmo.cs2.dto.team;

import java.util.List;


public record TeamCardDto(TeamDto team, List<TournamentEntry> tournaments, List<MatchEntry> matches) {


    public record TournamentEntry(Long tournamentId, String tournamentName, String tournamentStatus,
                                  String registrationStatus) {
    }


    public record MatchEntry(Long matchId, Long tournamentId, String tournamentName, String stage,
                             Long opponentId, String opponentName, String result, Integer ownScore,
                             Integer opponentScore) {
    }
}
