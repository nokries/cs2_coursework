package ru.itmo.cs2.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "team_affiliation")
public class TeamAffiliation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "team_affiliation_id")
    private Long teamAffiliationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "role", length=32)
    private String role;

    @Column(name = "join_time", nullable=false, insertable=false, updatable=false)
    private OffsetDateTime joinTime;

    @Column(name = "leave_time", insertable=false, updatable=false)
    private OffsetDateTime leaveTime;

    @Column(name = "is_captain", nullable=false)
    private Boolean captain;

    public TeamAffiliation() {
    }

    public Long getTeamAffiliationId() {
        return teamAffiliationId;
    }

    public void setTeamAffiliationId(Long teamAffiliationId) {
        this.teamAffiliationId = teamAffiliationId;
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public OffsetDateTime getJoinTime() {
        return joinTime;
    }

    public void setJoinTime(OffsetDateTime joinTime) {
        this.joinTime = joinTime;
    }

    public OffsetDateTime getLeaveTime() {
        return leaveTime;
    }

    public void setLeaveTime(OffsetDateTime leaveTime) {
        this.leaveTime = leaveTime;
    }

    public Boolean getCaptain() {
        return captain;
    }

    public void setCaptain(Boolean captain) {
        this.captain = captain;
    }
}
