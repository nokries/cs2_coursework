package ru.itmo.cs2.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.cs2.dto.auth.AuthResponse;
import ru.itmo.cs2.dto.auth.LoginRequest;
import ru.itmo.cs2.dto.auth.RegisterRequest;
import ru.itmo.cs2.entity.Player;
import ru.itmo.cs2.entity.User;
import ru.itmo.cs2.exception.ConflictException;
import ru.itmo.cs2.exception.DbErrors;
import ru.itmo.cs2.exception.ForbiddenException;
import ru.itmo.cs2.repository.PlayerRepository;
import ru.itmo.cs2.repository.UserRepository;
import ru.itmo.cs2.security.JwtTokenProvider;
import ru.itmo.cs2.util.Validate;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthService(UserRepository userRepository, PlayerRepository playerRepository,
                       PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }


    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String login = Validate.text(request.login(), "Логин", 3, 255);
        String nickname = Validate.text(request.nickname(), "Никнейм", 2, 255);
        String name = Validate.text(request.name(), "Имя", 2, 255);
        String email = Validate.email(request.email());
        String password = Validate.password(request.password());
        int age = Validate.intInRange(request.age(), "Возраст", 10, 100);

        if (userRepository.existsByLogin(login)) {
            throw new ConflictException("Логин уже занят");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Адрес электронной почты уже используется");
        }
        if (playerRepository.existsByNickname(nickname)) {
            throw new ConflictException("Никнейм уже занят");
        }

        User user = new User();
        user.setLogin(login);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        DbErrors.call(() -> userRepository.saveAndFlush(user));

        Player player = new Player();
        player.setUser(user);
        player.setName(name);
        player.setNickname(nickname);
        player.setAge(age);
        DbErrors.call(() -> playerRepository.saveAndFlush(player));

        return new AuthResponse(tokenProvider.generateToken(login), login, nickname);
    }


    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByLogin(request.login() == null ? "" : request.login().strip())
                .orElseThrow(() -> new ForbiddenException("Неверный логин или пароль"));
        if (request.password() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ForbiddenException("Неверный логин или пароль");
        }
        String nickname = playerRepository.findByUser_Login(user.getLogin()).map(Player::getNickname).orElse(null);
        return new AuthResponse(tokenProvider.generateToken(user.getLogin()), user.getLogin(), nickname);
    }
}
