package ru.itmo.cs2.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "game_map")
public class GameMap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "game_map_id")
    private Long gameMapId;

    @Column(name = "name", nullable=false, length=16)
    private String name;

    public GameMap() {
    }

    public Long getGameMapId() {
        return gameMapId;
    }

    public void setGameMapId(Long gameMapId) {
        this.gameMapId = gameMapId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
