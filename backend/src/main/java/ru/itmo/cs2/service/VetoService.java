package ru.itmo.cs2.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.veto.VetoActionRequest;
import ru.itmo.cs2.dto.veto.VetoStateDto;
import ru.itmo.cs2.entity.GameMap;
import ru.itmo.cs2.entity.MapVeto;
import ru.itmo.cs2.entity.Match;
import ru.itmo.cs2.entity.Team;
import ru.itmo.cs2.entity.TeamAffiliation;
import ru.itmo.cs2.entity.TournamentRules;
import ru.itmo.cs2.entity.VetoSession;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.InvalidRequestException;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.GameMapRepository;
import ru.itmo.cs2.repository.MapVetoRepository;
import ru.itmo.cs2.repository.MatchRepository;
import ru.itmo.cs2.repository.MatchResultRepository;
import ru.itmo.cs2.repository.TeamAffiliationRepository;
import ru.itmo.cs2.repository.TournamentRulesRepository;
import ru.itmo.cs2.repository.VetoSessionRepository;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


@Service
public class VetoService {

    public static final String WAITING = "waiting";
    public static final String ACTIVE = "active";
    public static final String COMPLETED = "completed";

    private final MatchRepository matchRepository;
    private final MatchResultRepository matchResultRepository;
    private final TournamentRulesRepository rulesRepository;
    private final TeamAffiliationRepository affiliationRepository;
    private final VetoSessionRepository sessionRepository;
    private final MapVetoRepository vetoRepository;
    private final GameMapRepository gameMapRepository;

    public VetoService(MatchRepository matchRepository, MatchResultRepository matchResultRepository,
                       TournamentRulesRepository rulesRepository, TeamAffiliationRepository affiliationRepository,
                       VetoSessionRepository sessionRepository, MapVetoRepository vetoRepository,
                       GameMapRepository gameMapRepository) {
        this.matchRepository = matchRepository;
        this.matchResultRepository = matchResultRepository;
        this.rulesRepository = rulesRepository;
        this.affiliationRepository = affiliationRepository;
        this.sessionRepository = sessionRepository;
        this.vetoRepository = vetoRepository;
        this.gameMapRepository = gameMapRepository;
    }


    @Transactional
    public VetoStateDto join(String login, Long matchId) {
        Match match = lockMatch(matchId);
        requireReadyForVeto(match);
        String side = captainSide(login, match);
        List<VetoScheme.Step> steps = scheme(match);

        VetoSession session = sessionRepository.findByMatch_MatchId(matchId).orElseGet(() -> newSession(match));
        if (!COMPLETED.equals(session.getStatus())) {
            if ("A".equals(side)) {
                session.setTeamAJoined(true);
            } else {
                session.setTeamBJoined(true);
            }
            if (WAITING.equals(session.getStatus())
                    && Boolean.TRUE.equals(session.getTeamAJoined()) && Boolean.TRUE.equals(session.getTeamBJoined())) {
                session.setStatus(ACTIVE);
                session.setStartTime(OffsetDateTime.now());
                setTurn(session, steps.get(0));
            }
        }
        DbErrors.call(() -> sessionRepository.saveAndFlush(session));
        return buildState(match, session, steps);
    }


    @Transactional
    public VetoStateDto performAction(String login, Long matchId, VetoActionRequest request) {
        Match match = lockMatch(matchId);
        VetoSession session = sessionRepository.findByMatch_MatchId(matchId)
                .orElseThrow(() -> new NotFoundException("Вето для этого матча ещё не начато"));
        if (!ACTIVE.equals(session.getStatus())) {
            throw new ConflictException(COMPLETED.equals(session.getStatus())
                    ? "Вето уже завершено" : "Вето ещё не началось: ожидается подключение обоих капитанов");
        }

        String side = captainSide(login, match);
        List<VetoScheme.Step> steps = scheme(match);
        VetoScheme.Step step = steps.get(session.getPhaseNumber());
        if (!step.team().equals(side)) {
            throw new ForbiddenException("Сейчас не ваш ход");
        }

        List<GameMap> pool = gameMapRepository.findAllByOrderByGameMapId();
        List<MapVeto> done = vetoRepository.findByMatch_MatchIdOrderByOrderNumber(matchId);
        GameMap map = findMap(pool, request.mapName());
        Set<Long> used = new HashSet<>();
        done.forEach(v -> used.add(v.getGameMap().getGameMapId()));
        if (used.contains(map.getGameMapId())) {
            throw new ConflictException("Карта «" + map.getName() + "» уже исключена или выбрана");
        }

        String mapSide = "ct";
        if (VetoScheme.PICK.equals(step.action())) {
            mapSide = request.side() == null ? "" : request.side().strip().toLowerCase();
            if (!mapSide.equals("ct") && !mapSide.equals("t")) {
                throw new InvalidRequestException("Для пика укажите сторону: ct или t");
            }
        }

        Team team = "A".equals(side) ? match.getTeamA() : match.getTeamB();
        saveAction(match, team, map, step.action(), mapSide, session.getPhaseNumber() + 1);
        used.add(map.getGameMapId());
        session.setPhaseNumber(session.getPhaseNumber() + 1);

        if (session.getPhaseNumber() < steps.size()) {
            setTurn(session, steps.get(session.getPhaseNumber()));
        } else {
            GameMap decider = pool.stream().filter(m -> !used.contains(m.getGameMapId())).findFirst()
                    .orElseThrow(() -> new IllegalStateException("После последнего шага вето не осталось свободной карты"));
            saveAction(match, team, decider, VetoScheme.PICK, "ct", session.getPhaseNumber() + 1);
            session.setStatus(COMPLETED);
            session.setEndTime(OffsetDateTime.now());
            session.setCurrentTurn(null);
            session.setCurrentPhase(null);
        }
        DbErrors.call(() -> sessionRepository.saveAndFlush(session));
        return buildState(match, session, steps);
    }


    @Transactional(readOnly = true)
    public VetoStateDto getState(Long matchId) {
        Match match = matchRepository.findById(matchId).orElseThrow(() -> new NotFoundException("Матч не найден"));
        VetoSession session = sessionRepository.findByMatch_MatchId(matchId)
                .orElseThrow(() -> new NotFoundException("Вето для этого матча ещё не начато"));
        return buildState(match, session, scheme(match));
    }

    private Match lockMatch(Long matchId) {
        return matchRepository.findByIdForUpdate(matchId).orElseThrow(() -> new NotFoundException("Матч не найден"));
    }

    private void requireReadyForVeto(Match match) {
        if (match.getTeamB() == null) {
            throw new ConflictException("Соперник в матче ещё не определён");
        }
        if (matchResultRepository.findByMatch_MatchId(match.getMatchId()).isPresent()) {
            throw new ConflictException("Матч уже сыгран");
        }
    }


    private String captainSide(String login, Match match) {
        if (isCaptain(login, match.getTeamA())) {
            return "A";
        }
        if (match.getTeamB() != null && isCaptain(login, match.getTeamB())) {
            return "B";
        }
        throw new ForbiddenException("Вы не являетесь капитаном команды этого матча");
    }

    private boolean isCaptain(String login, Team team) {
        return affiliationRepository.findByTeam_TeamIdAndCaptainTrueAndLeaveTimeIsNull(team.getTeamId())
                .map(TeamAffiliation::getPlayer)
                .map(p -> p.getUser().getLogin().equals(login))
                .orElse(false);
    }

    private List<VetoScheme.Step> scheme(Match match) {
        TournamentRules rules = rulesRepository.findByTournament_TournamentId(match.getTournament().getTournamentId())
                .orElseThrow(() -> new NotFoundException("Регламент турнира не найден"));
        if (!VetoScheme.STANDARD_CS2.equals(rules.getVetoType())) {
            throw new InvalidRequestException("Неизвестная схема вето: " + rules.getVetoType());
        }
        return VetoScheme.build(match.getTypeBestOf(), gameMapRepository.findAll().size());
    }

    private VetoSession newSession(Match match) {
        VetoSession s = new VetoSession();
        s.setMatch(match);
        s.setStatus(WAITING);
        s.setTeamAJoined(false);
        s.setTeamBJoined(false);
        s.setPhaseNumber(0);
        s.setCreationTime(OffsetDateTime.now());
        return s;
    }

    private void setTurn(VetoSession session, VetoScheme.Step step) {
        session.setCurrentTurn(step.team());
        session.setCurrentPhase(step.action());
    }

    private GameMap findMap(List<GameMap> pool, String name) {
        String wanted = name == null ? "" : name.strip();
        return pool.stream().filter(m -> m.getName().equalsIgnoreCase(wanted)).findFirst()
                .orElseThrow(() -> new NotFoundException("Карта «" + wanted + "» не найдена в пуле"));
    }

    private void saveAction(Match match, Team team, GameMap map, String action, String side, int order) {
        MapVeto v = new MapVeto();
        v.setMatch(match);
        v.setTeam(team);
        v.setGameMap(map);
        v.setActionType(action);
        v.setSide(side);
        v.setOrderNumber(order);
        DbErrors.call(() -> vetoRepository.saveAndFlush(v));
    }

    private VetoStateDto buildState(Match match, VetoSession session, List<VetoScheme.Step> steps) {
        List<GameMap> pool = gameMapRepository.findAllByOrderByGameMapId();
        List<MapVeto> done = vetoRepository.findByMatch_MatchIdOrderByOrderNumber(match.getMatchId());
        Set<Long> used = new HashSet<>();
        done.forEach(v -> used.add(v.getGameMap().getGameMapId()));

        List<VetoStateDto.ActionInfo> actions = done.stream()
                .map(v -> new VetoStateDto.ActionInfo(v.getOrderNumber(), v.getActionType(),
                        v.getTeam().getTeamId().equals(match.getTeamA().getTeamId()) ? "A" : "B",
                        v.getGameMap().getName(), v.getSide()))
                .toList();
        List<String> available = pool.stream().filter(m -> !used.contains(m.getGameMapId())).map(GameMap::getName)
                .toList();
        List<String> finalMaps = COMPLETED.equals(session.getStatus())
                ? done.stream().filter(v -> VetoScheme.PICK.equals(v.getActionType()))
                        .map(v -> v.getGameMap().getName()).toList()
                : List.of();

        Team a = match.getTeamA();
        Team b = match.getTeamB();
        return new VetoStateDto(match.getMatchId(), session.getStatus(), session.getCurrentTurn(),
                session.getCurrentPhase(), session.getPhaseNumber(), steps.size(),
                new VetoStateDto.TeamInfo(a.getTeamId(), a.getName(), Boolean.TRUE.equals(session.getTeamAJoined())),
                new VetoStateDto.TeamInfo(b.getTeamId(), b.getName(), Boolean.TRUE.equals(session.getTeamBJoined())),
                session.getStartTime(), session.getEndTime(), actions, available, finalMaps);
    }
}
