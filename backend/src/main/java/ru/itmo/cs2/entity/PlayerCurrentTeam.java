package ru.itmo.cs2.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.OffsetDateTime;


@Entity
@Immutable
@Table(name = "player_current_team")
public class PlayerCurrentTeam {

    @Id
    @Column(name = "player_id")
    private Long playerId;

    @Column(name = "nickname")
    private String nickname;

    @Column(name = "team_id")
    private Long teamId;

    @Column(name = "team_name")
    private String teamName;

    @Column(name = "team_tag")
    private String teamTag;

    @Column(name = "role")
    private String role;

    @Column(name = "is_captain")
    private Boolean captain;

    @Column(name = "join_time")
    private OffsetDateTime joinTime;

    @Column(name = "login")
    private String login;

    protected PlayerCurrentTeam() {
    }

    public String getLogin() {
        return login;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public String getNickname() {
        return nickname;
    }

    public Long getTeamId() {
        return teamId;
    }

    public String getTeamName() {
        return teamName;
    }

    public String getTeamTag() {
        return teamTag;
    }

    public String getRole() {
        return role;
    }

    public Boolean getCaptain() {
        return captain;
    }

    public OffsetDateTime getJoinTime() {
        return joinTime;
    }

    public boolean hasTeam() {
        return teamId != null;
    }
}
