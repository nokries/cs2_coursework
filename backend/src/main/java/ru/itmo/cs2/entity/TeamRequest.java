package ru.itmo.cs2.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "team_request")
public class TeamRequest {

    public static final String INVITATION = "invitation";
    public static final String APPLICATION = "application";

    public static final String PENDING = "pending";
    public static final String ACCEPTED = "accepted";
    public static final String DECLINED = "declined";
    public static final String CANCELLED = "cancelled";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "team_request_id")
    private Long teamRequestId;

    @Column(name = "kind", nullable = false, length = 16)
    private String kind;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "role", length = 32)
    private String role;

    @Column(name = "message", length = 255)
    private String message;

    @Column(name = "creation_time", nullable = false)
    private OffsetDateTime creationTime;

    @Column(name = "resolve_time")
    private OffsetDateTime resolveTime;

    public TeamRequest() {
    }

    @PrePersist
    void onCreate() {
        if (creationTime == null) {
            creationTime = OffsetDateTime.now();
        }
        if (status == null) {
            status = PENDING;
        }
    }

    public boolean isPending() {
        return PENDING.equals(status);
    }

    public boolean isInvitation() {
        return INVITATION.equals(kind);
    }

    public Long getTeamRequestId() { return teamRequestId; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public OffsetDateTime getCreationTime() { return creationTime; }
    public OffsetDateTime getResolveTime() { return resolveTime; }
    public void setResolveTime(OffsetDateTime resolveTime) { this.resolveTime = resolveTime; }
}
