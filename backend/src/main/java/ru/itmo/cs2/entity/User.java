package ru.itmo.cs2.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "email", nullable=false, length=128)
    private String email;

    @Column(name = "login", nullable=false, length=255)
    private String login;

    @Column(name = "password_hash", nullable=false, length=255)
    private String passwordHash;

    @Column(name = "creation_time", nullable=false)
    private OffsetDateTime creationTime;

    public User() {
    }

    @PrePersist
    void onCreate() {
        if (creationTime == null) {
            creationTime = OffsetDateTime.now();
        }
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public OffsetDateTime getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(OffsetDateTime creationTime) {
        this.creationTime = creationTime;
    }
}
