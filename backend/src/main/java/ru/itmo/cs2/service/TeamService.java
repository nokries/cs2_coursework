package ru.itmo.cs2.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.team.CreateTeamRequest;
import ru.itmo.cs2.dto.team.MemberDto;
import ru.itmo.cs2.dto.team.TeamCardDto;
import ru.itmo.cs2.dto.team.TeamDto;
import ru.itmo.cs2.dto.team.TransferCaptainRequest;
import ru.itmo.cs2.dto.team.UpdateTeamRequest;
import ru.itmo.cs2.entity.Match;
import ru.itmo.cs2.entity.MatchResult;
import ru.itmo.cs2.entity.Player;
import ru.itmo.cs2.entity.Team;
import ru.itmo.cs2.entity.TeamAffiliation;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.MatchRepository;
import ru.itmo.cs2.repository.MatchResultRepository;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.repository.TeamAffiliationRepository;
import ru.itmo.cs2.repository.TeamRepository;
import ru.itmo.cs2.repository.TeamRequestRepository;
import ru.itmo.cs2.repository.TournamentRegistrationRepository;
import ru.itmo.cs2.util.Validate;

import java.util.List;


@Service
public class TeamService {

    private final PlayerService playerService;
    private final PlayerRepository playerRepository;
    private final TeamRepository teamRepository;
    private final TeamAffiliationRepository affiliationRepository;
    private final TeamRequestRepository requestRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final MatchRepository matchRepository;
    private final MatchResultRepository matchResultRepository;
    public static final int LINEUP_SIZE = 5;
    public static final int MAX_ROSTER = LINEUP_SIZE;

    @PersistenceContext
    private EntityManager entityManager;

    public TeamService(PlayerService playerService, PlayerRepository playerRepository, TeamRepository teamRepository,
                       TeamAffiliationRepository affiliationRepository, TeamRequestRepository requestRepository,
                       TournamentRegistrationRepository registrationRepository,
                       MatchRepository matchRepository, MatchResultRepository matchResultRepository) {
        this.matchRepository = matchRepository;
        this.matchResultRepository = matchResultRepository;
        this.requestRepository = requestRepository;
        this.registrationRepository = registrationRepository;
        this.playerService = playerService;
        this.playerRepository = playerRepository;
        this.teamRepository = teamRepository;
        this.affiliationRepository = affiliationRepository;
    }

    @Transactional
    public TeamDto createTeam(String login, CreateTeamRequest request) {
        Player player = playerService.requirePlayer(login);
        String name = Validate.text(request.name(), "Название команды", 2, 128);
        String tag = Validate.text(request.tag(), "Тег команды", 2, 16);
        String role = Validate.optionalText(request.captainRole(), "Роль", 32);

        if (affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(player.getPlayerId()).isPresent()) {
            throw new ConflictException("Вы уже состоите в активной команде");
        }
        if (teamRepository.existsByName(name)) {
            throw new ConflictException("Команда с таким названием уже существует");
        }
        if (teamRepository.existsByTag(tag)) {
            throw new ConflictException("Команда с таким тегом уже существует");
        }

        Team team = new Team();
        team.setName(name);
        team.setTag(tag);
        team.setActive(true);
        DbErrors.call(() -> teamRepository.saveAndFlush(team));

        TeamAffiliation captain = newAffiliation(team, player, role, true);
        DbErrors.call(() -> affiliationRepository.saveAndFlush(captain));
        return toDto(team);
    }


    TeamAffiliation joinTeam(Team team, Player player, String role) {
        if (!Boolean.TRUE.equals(team.getActive())) {
            throw new ConflictException("Команда расформирована");
        }
        if (affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(player.getPlayerId()).isPresent()) {
            throw new ConflictException("Игрок уже состоит в активной команде");
        }
        if (affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(team.getTeamId()).size() >= MAX_ROSTER) {
            throw new ConflictException("В команде уже " + MAX_ROSTER + " игроков - это максимум");
        }
        TeamAffiliation member = newAffiliation(team, player, role, false);
        DbErrors.call(() -> affiliationRepository.saveAndFlush(member));
        entityManager.refresh(member); // join_time проставляет БД (DEFAULT NOW())
        return member;
    }


    @Transactional
    public void leaveTeam(String login) {
        Player player = playerService.requirePlayer(login);
        TeamAffiliation own = affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(player.getPlayerId())
                .orElseThrow(() -> new ConflictException("Вы не состоите в активной команде"));
        if (Boolean.TRUE.equals(own.getCaptain())) {
            throw new ConflictException(
                    "Капитан не может покинуть команду: передайте капитанство другому игроку или расформируйте команду");
        }
        DbErrors.run(() -> affiliationRepository.leave(own.getTeamAffiliationId()));
    }


    @Transactional
    public void removeMember(String captainLogin, Long playerId) {
        TeamAffiliation captain = requireCaptain(captainLogin);
        TeamAffiliation target = requireMemberOf(captain.getTeam(), playerId);
        if (Boolean.TRUE.equals(target.getCaptain())) {
            throw new ConflictException("Капитана нельзя исключить: передайте капитанство или расформируйте команду");
        }
        DbErrors.run(() -> affiliationRepository.leave(target.getTeamAffiliationId()));
    }


    @Transactional
    public TeamDto transferCaptain(String captainLogin, TransferCaptainRequest request) {
        TeamAffiliation captain = requireCaptain(captainLogin);
        Long playerId = Validate.required(request.playerId(), "Игрок");
        TeamAffiliation target = requireMemberOf(captain.getTeam(), playerId);
        if (target.getTeamAffiliationId().equals(captain.getTeamAffiliationId())) {
            throw new ConflictException("Вы уже капитан этой команды");
        }
        captain.setCaptain(false);
        DbErrors.call(() -> affiliationRepository.saveAndFlush(captain));
        target.setCaptain(true);
        DbErrors.call(() -> affiliationRepository.saveAndFlush(target));
        return toDto(captain.getTeam());
    }


    @Transactional
    public TeamDto updateTeam(String captainLogin, UpdateTeamRequest request) {
        Team team = requireCaptain(captainLogin).getTeam();

        String name = Validate.optionalText(request.name(), "Название команды", 128);
        if (name != null && !name.equals(team.getName())) {
            Validate.text(name, "Название команды", 2, 128);
            if (teamRepository.existsByName(name)) {
                throw new ConflictException("Команда с таким названием уже существует");
            }
            team.setName(name);
        }
        String tag = Validate.optionalText(request.tag(), "Тег команды", 16);
        if (tag != null && !tag.equals(team.getTag())) {
            Validate.text(tag, "Тег команды", 2, 16);
            if (teamRepository.existsByTag(tag)) {
                throw new ConflictException("Команда с таким тегом уже существует");
            }
            team.setTag(tag);
        }
        DbErrors.call(() -> teamRepository.saveAndFlush(team));
        return toDto(team);
    }


    @Transactional
    public void disbandTeam(String captainLogin) {
        TeamAffiliation captain = requireCaptain(captainLogin);
        Long teamId = captain.getTeam().getTeamId();
        DbErrors.run(() -> {
            Team team = teamRepository.findById(teamId).orElseThrow();
            team.setActive(false);
            teamRepository.saveAndFlush(team);
            requestRepository.cancelPendingOfTeam(teamId);
            registrationRepository.rejectPlannedByTeam(teamId);
            affiliationRepository.leaveAll(teamId);
        });
    }


    @Transactional(readOnly = true)
    public List<TeamDto> listActiveTeams() {
        return teamRepository.findByActiveTrueOrderByName().stream().map(this::toDto).toList();
    }


    @Transactional(readOnly = true)
    public TeamCardDto getCard(Long teamId) {
        Team team = teamRepository.findById(teamId).orElseThrow(() -> new NotFoundException("Команда не найдена"));
        List<TeamCardDto.TournamentEntry> tournaments = registrationRepository
                .findByTeam_TeamIdOrderByTournamentRegistrationIdDesc(teamId).stream()
                .map(r -> new TeamCardDto.TournamentEntry(r.getTournament().getTournamentId(),
                        r.getTournament().getName(), r.getTournament().getStatus(), r.getStatus()))
                .toList();
        List<TeamCardDto.MatchEntry> matches = matchRepository
                .findByTeamA_TeamIdOrTeamB_TeamIdOrderByMatchIdDesc(teamId, teamId).stream()
                .map(m -> toMatchEntry(m, teamId))
                .toList();
        return new TeamCardDto(toDto(team), tournaments, matches);
    }

    private TeamCardDto.MatchEntry toMatchEntry(Match m, Long teamId) {
        boolean isA = m.getTeamA().getTeamId().equals(teamId);
        Team opponent = isA ? m.getTeamB() : m.getTeamA();
        MatchResult r = matchResultRepository.findByMatch_MatchId(m.getMatchId()).orElse(null);
        String result = null;
        Integer own = null;
        Integer other = null;
        if (r != null) {
            result = r.getWinnerTeam().getTeamId().equals(teamId) ? "win" : "loss";
            own = isA ? r.getTeamAScore() : r.getTeamBScore();
            other = isA ? r.getTeamBScore() : r.getTeamAScore();
        }
        return new TeamCardDto.MatchEntry(m.getMatchId(), m.getTournament().getTournamentId(),
                m.getTournament().getName(), m.getStage(), opponent == null ? null : opponent.getTeamId(),
                opponent == null ? null : opponent.getName(), result, own, other);
    }


    @Transactional(readOnly = true)
    public List<MemberDto> getRoster(Long teamId) {
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("Команда не найдена");
        }
        return affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(teamId).stream().map(this::toMember).toList();
    }


    TeamAffiliation requireCaptain(String login) {
        Player player = playerService.requirePlayer(login);
        TeamAffiliation affiliation = affiliationRepository
                .findByPlayer_PlayerIdAndLeaveTimeIsNull(player.getPlayerId())
                .orElseThrow(() -> new ForbiddenException("Вы не состоите в активной команде"));
        if (!Boolean.TRUE.equals(affiliation.getCaptain())) {
            throw new ForbiddenException("Операция доступна только капитану команды");
        }
        return affiliation;
    }

    private TeamAffiliation requireMemberOf(Team team, Long playerId) {
        return affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(playerId)
                .filter(a -> a.getTeam().getTeamId().equals(team.getTeamId()))
                .orElseThrow(() -> new NotFoundException("Игрок не состоит в вашей команде"));
    }

    private TeamAffiliation newAffiliation(Team team, Player player, String role, boolean captain) {
        TeamAffiliation a = new TeamAffiliation();
        a.setTeam(team);
        a.setPlayer(player);
        a.setRole(role);
        a.setCaptain(captain);
        return a;
    }

    private TeamDto toDto(Team team) {
        List<TeamAffiliation> roster = affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(team.getTeamId());
        String captain = roster.stream()
                .filter(a -> Boolean.TRUE.equals(a.getCaptain()))
                .map(a -> a.getPlayer().getNickname())
                .findFirst()
                .orElse(null);
        int size = roster.size();
        return new TeamDto(team.getTeamId(), team.getName(), team.getTag(), team.getActive(), captain, size,
                Math.max(0, LINEUP_SIZE - size), size >= MAX_ROSTER);
    }

    private MemberDto toMember(TeamAffiliation a) {
        Player p = a.getPlayer();
        return new MemberDto(p.getPlayerId(), p.getUser().getLogin(), p.getNickname(), a.getRole(), a.getCaptain(),
                a.getJoinTime());
    }
}
