package ru.itmo.cs2.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.match.MatchResultDto;
import ru.itmo.cs2.dto.match.RecordResultRequest;
import ru.itmo.cs2.entity.Match;
import ru.itmo.cs2.entity.MatchResult;
import ru.itmo.cs2.entity.Team;
import ru.itmo.cs2.entity.Tournament;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.InvalidRequestException;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.MatchRepository;
import ru.itmo.cs2.repository.MatchResultRepository;
import ru.itmo.cs2.repository.PlayerStatsRepository;
import ru.itmo.cs2.repository.StoredProcedureRepository;
import ru.itmo.cs2.repository.TeamRepository;
import ru.itmo.cs2.repository.TournamentRepository;
import ru.itmo.cs2.util.Validate;

import java.util.List;
import java.util.Optional;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final MatchResultRepository resultRepository;
    private final TeamRepository teamRepository;
    private final TournamentRepository tournamentRepository;
    private final PlayerStatsRepository statsRepository;
    private final StoredProcedureRepository procedures;

    @PersistenceContext
    private EntityManager entityManager;

    public MatchService(MatchRepository matchRepository, MatchResultRepository resultRepository,
                        TeamRepository teamRepository, TournamentRepository tournamentRepository,
                        PlayerStatsRepository statsRepository, StoredProcedureRepository procedures) {
        this.matchRepository = matchRepository;
        this.resultRepository = resultRepository;
        this.teamRepository = teamRepository;
        this.tournamentRepository = tournamentRepository;
        this.statsRepository = statsRepository;
        this.procedures = procedures;
    }


    @Transactional
    public MatchResultDto recordResult(String organizerLogin, Long matchId, RecordResultRequest request) {
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new NotFoundException("Матч не найден"));
        Tournament tournament = match.getTournament();
        if (!tournament.getCreatorLogin().equals(organizerLogin)) {
            throw new ForbiddenException("Результат матча может вводить только организатор турнира");
        }
        if (resultRepository.findByMatch_MatchId(matchId).isPresent()) {
            throw new ConflictException("Результат этого матча уже введён");
        }

        Long winnerId = Validate.required(request.winnerTeamId(), "Победитель");
        int scoreA = Validate.intInRange(request.teamAScore(), "Счёт команды A", 0, 1000);
        int scoreB = Validate.intInRange(request.teamBScore(), "Счёт команды B", 0, 1000);
        Validate.cs2Score(scoreA, scoreB);
        int duration = Validate.intInRange(request.durationMinutes(), "Длительность матча", 1, 1000);
        Team winner = teamRepository.findById(winnerId)
                .orElseThrow(() -> new NotFoundException("Команда-победитель не найдена"));
        List<RecordResultRequest.PlayerKda> players = request.players() == null ? List.of() : request.players();
        for (RecordResultRequest.PlayerKda p : players) {
            Validate.required(p.playerId(), "Игрок");
            Validate.intInRange(p.kills(), "Убийства", 0, 1000);
            Validate.intInRange(p.deaths(), "Смерти", 0, 1000);
            Validate.intInRange(p.assists(), "Помощи", 0, 1000);
        }

        MatchResult result = new MatchResult();
        result.setMatch(match);
        result.setWinnerTeam(winner);
        result.setTeamAScore(scoreA);
        result.setTeamBScore(scoreB);
        result.setDurationMinutes(duration);
        DbErrors.call(() -> resultRepository.saveAndFlush(result));
        Long resultId = result.getMatchResultId();

        Long tournamentId = tournament.getTournamentId();
        for (RecordResultRequest.PlayerKda p : players) {
            int updated = DbErrors.call(
                    () -> statsRepository.addKda(p.playerId(), tournamentId, p.kills(), p.deaths(), p.assists()));
            if (updated == 0) {
                throw new InvalidRequestException("Игрок " + p.playerId() + " не участвовал в этом матче");
            }
        }

        List<Object[]> rows = DbErrors.call(() -> procedures.createNextMatchIfPossible(matchId, winnerId));
        Object[] row = rows.get(0);
        Long nextMatchId = row[0] == null ? null : ((Number) row[0]).longValue();
        Long championId = row[1] == null ? null : ((Number) row[1]).longValue();

        entityManager.flush();
        entityManager.clear();
        String status = tournamentRepository.findById(tournamentId).map(Tournament::getStatus).orElse(null);
        return new MatchResultDto(resultId, matchId, winnerId, scoreA, scoreB, duration, nextMatchId, championId,
                status);
    }

    @Transactional(readOnly = true)
    public Optional<MatchResultDto> getResult(Long matchId) {
        return resultRepository.findByMatch_MatchId(matchId).map(r -> new MatchResultDto(r.getMatchResultId(),
                matchId, r.getWinnerTeam().getTeamId(), r.getTeamAScore(), r.getTeamBScore(),
                r.getDurationMinutes(), null, null, r.getMatch().getTournament().getStatus()));
    }
}
