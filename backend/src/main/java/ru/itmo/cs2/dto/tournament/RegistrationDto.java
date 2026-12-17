package ru.itmo.cs2.dto.tournament;

import java.time.OffsetDateTime;

public record RegistrationDto(Long registrationId, Long teamId, String teamName, String status,
                              OffsetDateTime applicationTime) {
}
