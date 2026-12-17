package ru.itmo.cs2.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "tournament_registration")
public class TournamentRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tournament_registration_id")
    private Long tournamentRegistrationId;

    @Column(name = "application_time", nullable=false)
    private OffsetDateTime applicationTime;

    @Column(name = "status", nullable=false, length=32)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    public TournamentRegistration() {
    }

    @PrePersist
    void onCreate() {
        if (applicationTime == null) {
            applicationTime = OffsetDateTime.now();
        }
    }

    public Long getTournamentRegistrationId() {
        return tournamentRegistrationId;
    }

    public void setTournamentRegistrationId(Long tournamentRegistrationId) {
        this.tournamentRegistrationId = tournamentRegistrationId;
    }

    public OffsetDateTime getApplicationTime() {
        return applicationTime;
    }

    public void setApplicationTime(OffsetDateTime applicationTime) {
        this.applicationTime = applicationTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Tournament getTournament() {
        return tournament;
    }

    public void setTournament(Tournament tournament) {
        this.tournament = tournament;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }
}
