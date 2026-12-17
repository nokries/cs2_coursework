package ru.itmo.cs2.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "tournament_rules")
public class TournamentRules {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tournament_rules_id")
    private Long tournamentRulesId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @Column(name = "max_teams", nullable=false)
    private Integer maxTeams;

    @Column(name = "max_players_in_team", nullable=false)
    private Integer maxPlayersInTeam;

    @Column(name = "min_players_in_team", nullable=false)
    private Integer minPlayersInTeam;

    @Column(name = "veto_type", nullable=false, length=32)
    private String vetoType;

    @Column(name = "additional_rules", length=2000)
    private String additionalRules;


    public TournamentRules() {
    }

    public Long getTournamentRulesId() {
        return tournamentRulesId;
    }

    public void setTournamentRulesId(Long tournamentRulesId) {
        this.tournamentRulesId = tournamentRulesId;
    }

    public Tournament getTournament() {
        return tournament;
    }

    public void setTournament(Tournament tournament) {
        this.tournament = tournament;
    }

    public Integer getMaxTeams() {
        return maxTeams;
    }

    public void setMaxTeams(Integer maxTeams) {
        this.maxTeams = maxTeams;
    }

    public Integer getMaxPlayersInTeam() {
        return maxPlayersInTeam;
    }

    public void setMaxPlayersInTeam(Integer maxPlayersInTeam) {
        this.maxPlayersInTeam = maxPlayersInTeam;
    }

    public Integer getMinPlayersInTeam() {
        return minPlayersInTeam;
    }

    public void setMinPlayersInTeam(Integer minPlayersInTeam) {
        this.minPlayersInTeam = minPlayersInTeam;
    }

    public String getVetoType() {
        return vetoType;
    }

    public void setVetoType(String vetoType) {
        this.vetoType = vetoType;
    }

    public String getAdditionalRules() {
        return additionalRules;
    }

    public void setAdditionalRules(String additionalRules) {
        this.additionalRules = additionalRules;
    }
}
