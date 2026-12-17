package ru.itmo.cs2.dto.player;

public record ChangePasswordRequest(String currentPassword, String newPassword, String confirmPassword) {
}
