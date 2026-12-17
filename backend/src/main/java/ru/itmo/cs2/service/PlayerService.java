package ru.itmo.cs2.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.player.ChangePasswordRequest;
import ru.itmo.cs2.dto.player.PlayerDto;
import ru.itmo.cs2.dto.player.PlayerListItem;
import ru.itmo.cs2.dto.player.UpdateProfileRequest;
import ru.itmo.cs2.entity.Player;
import ru.itmo.cs2.entity.User;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.exception.InvalidRequestException;
import ru.itmo.cs2.exception.NotFoundException;
import ru.itmo.cs2.repository.PlayerCurrentTeamRepository;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.repository.UserRepository;
import ru.itmo.cs2.util.Validate;

import java.util.List;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;
    private final PlayerCurrentTeamRepository currentTeamRepository;
    private final PasswordEncoder passwordEncoder;

    public PlayerService(PlayerRepository playerRepository, UserRepository userRepository,
                         PlayerCurrentTeamRepository currentTeamRepository, PasswordEncoder passwordEncoder) {
        this.playerRepository = playerRepository;
        this.userRepository = userRepository;
        this.currentTeamRepository = currentTeamRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PlayerDto getProfile(String login) {
        return toDto(requirePlayer(login));
    }

    @Transactional
    public PlayerDto updateProfile(String login, UpdateProfileRequest request) {
        Player player = requirePlayer(login);
        User user = player.getUser();

        String nickname = Validate.optionalText(request.nickname(), "Никнейм", 255);
        if (nickname != null && !nickname.equals(player.getNickname())) {
            Validate.text(nickname, "Никнейм", 2, 255);
            if (playerRepository.existsByNickname(nickname)) {
                throw new ConflictException("Никнейм уже занят");
            }
            player.setNickname(nickname);
        }

        if (request.email() != null && !request.email().isBlank()) {
            String email = Validate.email(request.email());
            if (!email.equals(user.getEmail())) {
                if (userRepository.existsByEmail(email)) {
                    throw new ConflictException("Адрес электронной почты уже используется");
                }
                user.setEmail(email);
            }
        }

        DbErrors.run(() -> {
            userRepository.saveAndFlush(user);
            playerRepository.saveAndFlush(player);
        });
        return toDto(player);
    }


    @Transactional
    public void changePassword(String login, ChangePasswordRequest request) {
        if (isEmpty(request.currentPassword()) || isEmpty(request.newPassword())
                || isEmpty(request.confirmPassword())) {
            throw new InvalidRequestException("Все поля обязательны для заполнения");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new InvalidRequestException("Новый пароль и подтверждение не совпадают");
        }
        Validate.password(request.newPassword());

        User user = userRepository.findByLogin(login).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ForbiddenException("Текущий пароль указан неверно");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }


    @Transactional(readOnly = true)
    public List<PlayerListItem> listPlayers() {
        return currentTeamRepository.findAllByOrderByNickname().stream()
                .map(v -> new PlayerListItem(v.getPlayerId(), v.getLogin(), v.getNickname(), v.getTeamId(), v.getTeamName(),
                        v.getTeamTag(), v.getRole(), v.getCaptain()))
                .toList();
    }


    Player requirePlayer(String login) {
        return playerRepository.findByUser_Login(login)
                .orElseThrow(() -> new NotFoundException("У пользователя «" + login + "» нет игрового профиля"));
    }

    private PlayerDto toDto(Player p) {
        return new PlayerDto(p.getPlayerId(), p.getUser().getLogin(), p.getUser().getEmail(), p.getName(),
                p.getNickname(), p.getAge());
    }

    private static boolean isEmpty(String s) {
        return s == null || s.isEmpty();
    }
}
