package ru.itmo.cs2.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "map_veto")
public class MapVeto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "map_veto_id")
    private Long mapVetoId;

    @Column(name = "action_type", nullable=false, length=16)
    private String actionType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_map_id", nullable = false)
    private GameMap gameMap;

    @Column(name = "side", nullable=false, length=16)
    private String side;

    @Column(name = "order_number", nullable=false)
    private Integer orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    public MapVeto() {
    }

    public Long getMapVetoId() {
        return mapVetoId;
    }

    public void setMapVetoId(Long mapVetoId) {
        this.mapVetoId = mapVetoId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public GameMap getGameMap() {
        return gameMap;
    }

    public void setGameMap(GameMap gameMap) {
        this.gameMap = gameMap;
    }

    public String getSide() {
        return side;
    }

    public void setSide(String side) {
        this.side = side;
    }

    public Integer getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(Integer orderNumber) {
        this.orderNumber = orderNumber;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }
}
