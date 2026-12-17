package ru.itmo.cs2.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "team")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "team_id")
    private Long teamId;

    @Column(name = "name", nullable=false, length=128)
    private String name;

    @Column(name = "tag", nullable=false, length=16)
    private String tag;

    @Column(name = "creation_time", nullable=false)
    private OffsetDateTime creationTime;

    @Column(name = "is_active", nullable=false)
    private Boolean active;

    public Team() {
    }

    @PrePersist
    void onCreate() {
        if (creationTime == null) {
            creationTime = OffsetDateTime.now();
        }
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public OffsetDateTime getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(OffsetDateTime creationTime) {
        this.creationTime = creationTime;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
