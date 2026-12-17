package ru.itmo.cs2.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.team.TeamRef;
import ru.itmo.cs2.dto.tournament.CreateTournamentRequest;
import ru.itmo.cs2.dto.tournament.MatchDto;
import ru.itmo.cs2.dto.tournament.RegistrationDto;
import ru.itmo.cs2.dto.tournament.TournamentDto;
import ru.itmo.cs2.dto.tournament.UpdateTournamentRequest;
import ru.itmo.cs2.entity.Match;
import ru.itmo.cs2.entity.Player;
import ru.itmo.cs2.entity.Team;
import ru.itmo.cs2.entity.TeamAffiliation;
import ru.itmo.cs2.entity.Tournament;
import ru.itmo.cs2.entity.TournamentRegistration;
import ru.itmo.cs2.entity.TournamentRules;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.InvalidRequestException;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.MatchRepository;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.repository.StoredProcedureRepository;
import ru.itmo.cs2.repository.TeamAffiliationRepository;
import ru.itmo.cs2.repository.TeamRepository;
import ru.itmo.cs2.repository.TournamentRegistrationRepository;
import ru.itmo.cs2.repository.TournamentRepository;
import ru.itmo.cs2.repository.TournamentRulesRepository;
import ru.itmo.cs2.repository.UserRepository;
import ru.itmo.cs2.util.Validate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;


@Service
public class TournamentService {

    public static final String FORMAT_SINGLE_ELIMINATION = "single_elimination";

    private final TournamentRepository tournamentRepository;
    private final TournamentRulesRepository rulesRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final TeamAffiliationRepository affiliationRepository;
    private final UserRepository userRepository;
    private final StoredProcedureRepository procedures;

    @PersistenceContext
    private EntityManager entityManager;

    public TournamentService(TournamentRepository tournamentRepository, TournamentRulesRepository rulesRepository,
                             TournamentRegistrationRepository registrationRepository, MatchRepository matchRepository,
                             TeamRepository teamRepository, PlayerRepository playerRepository,
                             TeamAffiliationRepository affiliationRepository, UserRepository userRepository,
                             StoredProcedureRepository procedures) {
        this.tournamentRepository = tournamentRepository;
        this.rulesRepository = rulesRepository;
        this.registrationRepository = registrationRepository;
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.affiliationRepository = affiliationRepository;
        this.userRepository = userRepository;
        this.procedures = procedures;
    }


    @Transactional
    public TournamentDto createTournament(String organizerLogin, CreateTournamentRequest request) {
        if (!userRepository.existsByLogin(organizerLogin)) {
            throw new NotFoundException("Пользователь не найден");
        }
        String name = Validate.text(request.name(), "Название турнира", 2, 128);
        String description = Validate.optionalText(request.description(), "Описание", 1000);
        String format = request.format() == null || request.format().isBlank()
                ? FORMAT_SINGLE_ELIMINATION : request.format().strip();
        if (!FORMAT_SINGLE_ELIMINATION.equals(format)) {
            throw new InvalidRequestException("Поддерживается только олимпийская система (single_elimination)");
        }
        LocalDate startDate = Validate.required(request.startDate(), "Дата начала");
        if (startDate.isBefore(LocalDate.now())) {
            throw new InvalidRequestException("Дата начала не может быть в прошлом");
        }
        int minPlayers = Validate.intInRange(request.minPlayersInTeam(), "Минимум игроков в команде", 1, 20);
        int maxPlayers = Validate.intInRange(request.maxPlayersInTeam(), "Максимум игроков в команде", 1, 20);
        if (maxPlayers < minPlayers) {
            throw new InvalidRequestException("Максимум игроков в команде не может быть меньше минимума");
        }
        int maxTeams = Validate.intInRange(request.maxTeams(), "Максимальное число команд", 2, 1024);
        if (Integer.bitCount(maxTeams) != 1) {
            throw new InvalidRequestException("Число команд в олимпийской системе - степень двойки: 2, 4, 8, 16, 32...");
        }
        String vetoType = request.vetoType() == null || request.vetoType().isBlank()
                ? VetoScheme.STANDARD_CS2 : request.vetoType().strip();
        if (!VetoScheme.STANDARD_CS2.equals(vetoType)) {
            throw new InvalidRequestException("Неизвестная схема вето: " + vetoType);
        }

        Tournament tournament = new Tournament();
        tournament.setName(name);
        tournament.setDescription(description);
        tournament.setFormat(format);
        tournament.setStatus("planned");
        tournament.setStartDate(startDate);
        tournament.setCreatorLogin(organizerLogin);

        TournamentRules rules = new TournamentRules();
        rules.setTournament(tournament);
        rules.setMaxTeams(maxTeams);
        rules.setMinPlayersInTeam(minPlayers);
        rules.setMaxPlayersInTeam(maxPlayers);
        rules.setVetoType(vetoType);
        rules.setAdditionalRules(Validate.optionalText(request.additionalRules(), "Дополнительные правила", 2000));

        DbErrors.run(() -> {
            tournamentRepository.saveAndFlush(tournament);
            rulesRepository.saveAndFlush(rules);
        });
        return toDto(tournament);
    }


    @Transactional
    public TournamentDto updateTournament(String login, Long tournamentId, UpdateTournamentRequest request) {
        Tournament tournament = requireOrganizer(login, tournamentId);

        String name = Validate.optionalText(request.name(), "Название турнира", 128);
        if (name != null) {
            Validate.text(name, "Название турнира", 2, 128);
            tournament.setName(name);
        }
        if (request.description() != null) {
            tournament.setDescription(Validate.optionalText(request.description(), "Описание", 1000));
        }
        if (request.status() != null && !request.status().isBlank()) {
            String status = request.status().strip();
            if (!List.of("planned", "active", "finished").contains(status)) {
                throw new InvalidRequestException("Неизвестный статус турнира: " + status);
            }
            if ("active".equals(status) && !"active".equals(tournament.getStatus())) {
                throw new InvalidRequestException("Турнир переводится в статус «active» только его запуском");
            }
            if ("finished".equals(tournament.getStatus()) && !"finished".equals(status)) {
                throw new ConflictException("Завершённый турнир нельзя вернуть в работу");
            }
            tournament.setStatus(status);
        }
        DbErrors.call(() -> tournamentRepository.saveAndFlush(tournament));
        return toDto(tournament);
    }


    @Transactional(readOnly = true)
    public List<TournamentDto> listTournaments(String status) {
        List<Tournament> list = status == null || status.isBlank()
                ? tournamentRepository.findAllByOrderByStartDateDesc()
                : tournamentRepository.findByStatusOrderByStartDate(status.strip());
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public TournamentDto getTournament(Long tournamentId) {
        return toDto(require(tournamentId));
    }


    @Transactional(readOnly = true)
    public List<RegistrationDto> listRegistrations(Long tournamentId) {
        require(tournamentId);
        return registrationRepository.findByTournament_TournamentIdOrderByTournamentRegistrationId(tournamentId)
                .stream()
                .map(r -> new RegistrationDto(r.getTournamentRegistrationId(), r.getTeam().getTeamId(),
                        r.getTeam().getName(), r.getStatus(), r.getApplicationTime()))
                .toList();
    }


    @Transactional(readOnly = true)
    public List<MatchDto> listMatches(Long tournamentId) {
        require(tournamentId);
        return matchRepository.findByTournament_TournamentIdOrderByMatchId(tournamentId).stream()
                .map(TournamentService::toMatchDto)
                .toList();
    }


    @Transactional
    public RegistrationDto registerTeam(String captainLogin, Long tournamentId, Long teamId) {
        Team team = teamRepository.findById(teamId).orElseThrow(() -> new NotFoundException("Команда не найдена"));
        requireCaptainOf(captainLogin, team);

        Long registrationId = DbErrors.call(() -> procedures.registerTeamForTournament(tournamentId, teamId));

        TournamentRegistration registration = registrationRepository.findById(registrationId).orElseThrow();
        return new RegistrationDto(registration.getTournamentRegistrationId(), team.getTeamId(), team.getName(),
                registration.getStatus(), registration.getApplicationTime());
    }


    @Transactional
    public void withdrawTeam(String captainLogin, Long tournamentId, Long teamId) {
        Team team = teamRepository.findById(teamId).orElseThrow(() -> new NotFoundException("Команда не найдена"));
        requireCaptainOf(captainLogin, team);
        DbErrors.call(() -> procedures.withdrawTeamFromTournament(tournamentId, teamId));
    }


    @Transactional
    public List<MatchDto> startTournament(String organizerLogin, Long tournamentId) {
        requireOrganizer(organizerLogin, tournamentId);

        DbErrors.call(() -> procedures.generateTournamentBracket(tournamentId));

        entityManager.flush();
        entityManager.clear(); // статус турнира изменила функция БД: сбрасываем устаревшие сущности
        return listMatches(tournamentId);
    }



    @Transactional(readOnly = true)
    public List<TeamRef> getRemainingTeams(Long tournamentId) {
        require(tournamentId);
        return DbErrors.call(() -> procedures.getRemainingTeams(tournamentId)).stream()
                .map(row -> new TeamRef(((Number) row[0]).longValue(), (String) row[1]))
                .toList();
    }


    @Transactional(readOnly = true)
    public Optional<TeamRef> getNextOpponent(Long tournamentId, Long teamId) {
        require(tournamentId);
        Long opponentId = DbErrors.call(() -> procedures.getNextOpponent(tournamentId, teamId));
        return opponentId == null
                ? Optional.empty()
                : teamRepository.findById(opponentId).map(t -> new TeamRef(t.getTeamId(), t.getName()));
    }

    Tournament requireOrganizer(String login, Long tournamentId) {
        Tournament tournament = require(tournamentId);
        if (!tournament.getCreatorLogin().equals(login)) {
            throw new ForbiddenException("Операция доступна только организатору турнира");
        }
        return tournament;
    }

    private Tournament require(Long tournamentId) {
        return tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new NotFoundException("Турнир не найден"));
    }

    private void requireCaptainOf(String login, Team team) {
        Player player = playerRepository.findByUser_Login(login)
                .orElseThrow(() -> new ForbiddenException("Операция доступна только капитану команды"));
        Optional<TeamAffiliation> captain = affiliationRepository
                .findByTeam_TeamIdAndCaptainTrueAndLeaveTimeIsNull(team.getTeamId());
        if (captain.isEmpty() || !captain.get().getPlayer().getPlayerId().equals(player.getPlayerId())) {
            throw new ForbiddenException("Подать заявку может только капитан команды");
        }
    }

    private TournamentDto toDto(Tournament t) {
        TournamentRules r = rulesRepository.findByTournament_TournamentId(t.getTournamentId()).orElse(null);
        return new TournamentDto(t.getTournamentId(), t.getName(), t.getDescription(), t.getFormat(), t.getStatus(),
                t.getStartDate(), t.getEndDate(), t.getCreatorLogin(),
                r == null ? null : r.getMaxTeams());
    }

    static MatchDto toMatchDto(Match m) {
        Team a = m.getTeamA();
        Team b = m.getTeamB();
        return new MatchDto(m.getMatchId(), m.getTournament().getTournamentId(), m.getStage(), m.getScheduleTime(),
                m.getTypeBestOf(), a.getTeamId(), a.getName(), b == null ? null : b.getTeamId(),
                b == null ? null : b.getName());
    }
}
