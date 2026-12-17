package ru.itmo.cs2.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.team.ApplyRequest;
import ru.itmo.cs2.dto.team.InviteRequest;
import ru.itmo.cs2.dto.team.TeamRequestDto;
import ru.itmo.cs2.entity.Player;
import ru.itmo.cs2.entity.Team;
import ru.itmo.cs2.entity.TeamAffiliation;
import ru.itmo.cs2.entity.TeamRequest;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.InvalidRequestException;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.repository.TeamAffiliationRepository;
import ru.itmo.cs2.repository.TeamRepository;
import ru.itmo.cs2.repository.TeamRequestRepository;
import ru.itmo.cs2.util.Validate;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


@Service
public class TeamRequestService {

    static final int MAX_PENDING_APPLICATIONS = 5;

    private final PlayerService playerService;
    private final TeamService teamService;
    private final PlayerRepository playerRepository;
    private final TeamRepository teamRepository;
    private final TeamAffiliationRepository affiliationRepository;
    private final TeamRequestRepository requestRepository;

    public TeamRequestService(PlayerService playerService, TeamService teamService, PlayerRepository playerRepository,
                              TeamRepository teamRepository, TeamAffiliationRepository affiliationRepository,
                              TeamRequestRepository requestRepository) {
        this.playerService = playerService;
        this.teamService = teamService;
        this.playerRepository = playerRepository;
        this.teamRepository = teamRepository;
        this.affiliationRepository = affiliationRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional
    public TeamRequestDto invite(String captainLogin, InviteRequest request) {
        TeamAffiliation captain = teamService.requireCaptain(captainLogin);
        Team team = captain.getTeam();
        Player invited = resolvePlayer(request);
        String role = Validate.optionalText(request.role(), "Роль", 32);
        String message = Validate.optionalText(request.message(), "Сообщение", 255);

        if (affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(invited.getPlayerId()).isPresent()) {
            throw new ConflictException("Игрок уже состоит в активной команде");
        }
        ensureRosterHasRoom(team);
        if (affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(team.getTeamId()).size() >= TeamService.LINEUP_SIZE) {
            throw new ConflictException("В команде уже собран основной состав из " + TeamService.LINEUP_SIZE
                    + " игроков - приглашать больше некого");
        }
        requestRepository.findByTeam_TeamIdAndPlayer_PlayerIdAndStatus(team.getTeamId(), invited.getPlayerId(),
                TeamRequest.PENDING).ifPresent(existing -> {
            throw new ConflictException(existing.isInvitation()
                    ? "Приглашение этому игроку уже отправлено"
                    : "Этот игрок уже подал заявку в вашу команду - примите её на вкладке «Приглашения и заявки»");
        });

        TeamRequest created = save(TeamRequest.INVITATION, team, invited, role, message);
        return toDto(created, captain.getPlayer(), true);
    }


    @Transactional
    public TeamRequestDto apply(String login, Long teamId, ApplyRequest request) {
        Player player = playerService.requirePlayer(login);
        Team team = teamRepository.findById(teamId).orElseThrow(() -> new NotFoundException("Команда не найдена"));
        String role = Validate.optionalText(request.role(), "Роль", 32);
        String message = Validate.optionalText(request.message(), "Сообщение", 255);

        if (!Boolean.TRUE.equals(team.getActive())) {
            throw new ConflictException("Команда расформирована");
        }
        if (affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(player.getPlayerId()).isPresent()) {
            throw new ConflictException("Вы уже состоите в активной команде: чтобы подать заявку, сначала покиньте её");
        }
        ensureRosterHasRoom(team);
        if (affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(teamId).size() >= TeamService.LINEUP_SIZE) {
            throw new ConflictException("В команде уже собран основной состав - заявки не принимаются");
        }
        requestRepository.findByTeam_TeamIdAndPlayer_PlayerIdAndStatus(teamId, player.getPlayerId(), TeamRequest.PENDING)
                .ifPresent(existing -> {
                    throw new ConflictException(existing.isInvitation()
                            ? "Эта команда уже пригласила вас - примите приглашение на вкладке «Приглашения и заявки»"
                            : "Заявка в эту команду уже подана");
                });
        if (requestRepository.countByPlayer_PlayerIdAndKindAndStatus(player.getPlayerId(), TeamRequest.APPLICATION,
                TeamRequest.PENDING) >= MAX_PENDING_APPLICATIONS) {
            throw new ConflictException("Одновременно можно держать не больше " + MAX_PENDING_APPLICATIONS
                    + " заявок: отмените лишние или дождитесь ответа");
        }

        TeamRequest created = save(TeamRequest.APPLICATION, team, player, role, message);
        return toDto(created, player, false);
    }


    @Transactional(readOnly = true)
    public List<TeamRequestDto> listMine(String login) {
        Player me = playerService.requirePlayer(login);
        List<TeamRequestDto> result = new ArrayList<>();
        requestRepository.findTop50ByPlayer_PlayerIdOrderByCreationTimeDesc(me.getPlayerId())
                .forEach(r -> result.add(toDto(r, me, false)));

        affiliationRepository.findByPlayer_PlayerIdAndLeaveTimeIsNull(me.getPlayerId())
                .filter(a -> Boolean.TRUE.equals(a.getCaptain()))
                .ifPresent(a -> requestRepository.findTop50ByTeam_TeamIdOrderByCreationTimeDesc(a.getTeam().getTeamId())
                        .forEach(r -> result.add(toDto(r, me, true))));

        result.sort(Comparator.comparing(TeamRequestDto::creationTime).reversed());
        return result;
    }


    @Transactional
    public TeamRequestDto accept(String login, Long requestId) {
        TeamRequest request = requirePending(requestId);
        Actor actor = recipient(login, request);
        teamService.joinTeam(request.getTeam(), request.getPlayer(), request.getRole());
        requestRepository.cancelPendingOfPlayerExcept(request.getPlayer().getPlayerId(), request.getTeamRequestId());
        Long teamId = request.getTeam().getTeamId();
        if (affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(teamId).size() >= TeamService.MAX_ROSTER) {
            requestRepository.cancelPendingOfTeamExcept(teamId, request.getTeamRequestId());
        }
        return resolve(request.getTeamRequestId(), TeamRequest.ACCEPTED, actor);
    }


    @Transactional
    public TeamRequestDto decline(String login, Long requestId) {
        TeamRequest request = requirePending(requestId);
        Actor actor = recipient(login, request);
        return resolve(request.getTeamRequestId(), TeamRequest.DECLINED, actor);
    }


    @Transactional
    public TeamRequestDto cancel(String login, Long requestId) {
        TeamRequest request = requirePending(requestId);
        Actor actor = request.isInvitation() ? captainOf(login, request) : applicantOf(login, request);
        return resolve(request.getTeamRequestId(), TeamRequest.CANCELLED, actor);
    }

    private record Actor(Player player, boolean asCaptain) {
    }


    private Actor recipient(String login, TeamRequest request) {
        return request.isInvitation() ? applicantOf(login, request) : captainOf(login, request);
    }

    private Actor applicantOf(String login, TeamRequest request) {
        Player player = playerService.requirePlayer(login);
        if (!player.getPlayerId().equals(request.getPlayer().getPlayerId())) {
            throw new ForbiddenException("Этот запрос адресован другому игроку");
        }
        return new Actor(player, false);
    }

    private Actor captainOf(String login, TeamRequest request) {
        TeamAffiliation captain = teamService.requireCaptain(login);
        if (!captain.getTeam().getTeamId().equals(request.getTeam().getTeamId())) {
            throw new ForbiddenException("Этот запрос относится к другой команде");
        }
        return new Actor(captain.getPlayer(), true);
    }

    private TeamRequest requirePending(Long requestId) {
        TeamRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Запрос не найден"));
        if (!request.isPending()) {
            throw new ConflictException("Запрос уже обработан");
        }
        return request;
    }

    private TeamRequestDto resolve(Long requestId, String status, Actor actor) {
        TeamRequest request = requestRepository.findById(requestId).orElseThrow();
        request.setStatus(status);
        request.setResolveTime(OffsetDateTime.now());
        DbErrors.call(() -> requestRepository.saveAndFlush(request));
        return toDto(request, actor.player(), actor.asCaptain());
    }

    private TeamRequest save(String kind, Team team, Player player, String role, String message) {
        TeamRequest request = new TeamRequest();
        request.setKind(kind);
        request.setTeam(team);
        request.setPlayer(player);
        request.setRole(role);
        request.setMessage(message);
        return DbErrors.call(() -> requestRepository.saveAndFlush(request));
    }

    private void ensureRosterHasRoom(Team team) {
        if (affiliationRepository.findByTeam_TeamIdAndLeaveTimeIsNull(team.getTeamId()).size() >= TeamService.MAX_ROSTER) {
            throw new ConflictException("В команде уже " + TeamService.MAX_ROSTER + " игроков - это максимум");
        }
    }

    private Player resolvePlayer(InviteRequest request) {
        if (request.playerId() != null) {
            return playerRepository.findById(request.playerId())
                    .orElseThrow(() -> new NotFoundException("Игрок не найден"));
        }
        String login = Validate.text(request.playerLogin(), "Логин игрока", 1, 255);
        return playerRepository.findByUser_Login(login)
                .orElseThrow(() -> new NotFoundException("Игрок с логином «" + login + "» не найден"));
    }


    private TeamRequestDto toDto(TeamRequest r, Player viewer, boolean viewerIsCaptain) {
        boolean invitation = r.isInvitation();
        String direction = (invitation != viewerIsCaptain) ? "incoming" : "outgoing";
        Player p = r.getPlayer();
        Team t = r.getTeam();
        return new TeamRequestDto(r.getTeamRequestId(), r.getKind(), r.getStatus(), direction,
                t.getTeamId(), t.getName(), t.getTag(),
                p.getPlayerId(), p.getUser().getLogin(), p.getNickname(),
                r.getRole(), r.getMessage(), r.getCreationTime(), r.getResolveTime());
    }
}
