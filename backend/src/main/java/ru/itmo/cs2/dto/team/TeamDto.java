package ru.itmo.cs2.dto.team;


public record TeamDto(Long teamId, String name, String tag, Boolean active, String captainNickname, int membersCount,
                      int openSlots, boolean full) {
}
