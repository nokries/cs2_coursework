package ru.itmo.cs2.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "veto_session")
public class VetoSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "veto_session_id")
    private Long vetoSessionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "status", nullable=false, length=32)
    private String status;

    @Column(name = "team_a_joined", nullable=false)
    private Boolean teamAJoined;

    @Column(name = "team_b_joined", nullable=false)
    private Boolean teamBJoined;

    @Column(name = "current_turn", length=32)
    private String currentTurn;

    @Column(name = "current_phase", length=32)
    private String currentPhase;

    @Column(name = "phase_number", nullable=false)
    private Integer phaseNumber;

    @Column(name = "start_time")
    private OffsetDateTime startTime;

    @Column(name = "end_time")
    private OffsetDateTime endTime;

    @Column(name = "creation_time", nullable=false)
    private OffsetDateTime creationTime;

    public VetoSession() {
    }

    @PrePersist
    void onCreate() {
        if (creationTime == null) {
            creationTime = OffsetDateTime.now();
        }
    }

    public Long getVetoSessionId() {
        return vetoSessionId;
    }

    public void setVetoSessionId(Long vetoSessionId) {
        this.vetoSessionId = vetoSessionId;
    }

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getTeamAJoined() {
        return teamAJoined;
    }

    public void setTeamAJoined(Boolean teamAJoined) {
        this.teamAJoined = teamAJoined;
    }

    public Boolean getTeamBJoined() {
        return teamBJoined;
    }

    public void setTeamBJoined(Boolean teamBJoined) {
        this.teamBJoined = teamBJoined;
    }

    public String getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(String currentTurn) {
        this.currentTurn = currentTurn;
    }

    public String getCurrentPhase() {
        return currentPhase;
    }

    public void setCurrentPhase(String currentPhase) {
        this.currentPhase = currentPhase;
    }

    public Integer getPhaseNumber() {
        return phaseNumber;
    }

    public void setPhaseNumber(Integer phaseNumber) {
        this.phaseNumber = phaseNumber;
    }

    public OffsetDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(OffsetDateTime startTime) {
        this.startTime = startTime;
    }

    public OffsetDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(OffsetDateTime endTime) {
        this.endTime = endTime;
    }

    public OffsetDateTime getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(OffsetDateTime creationTime) {
        this.creationTime = creationTime;
    }
}
