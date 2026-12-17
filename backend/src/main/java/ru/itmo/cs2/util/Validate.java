package ru.itmo.cs2.util;

import ru.itmo.cs2.exception.InvalidRequestException;

import java.util.regex.Pattern;

public final class Validate {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Validate() {
    }

    public static String text(String value, String field, int min, int max) {
        String v = value == null ? "" : value.strip();
        if (v.isEmpty()) {
            throw new InvalidRequestException("Поле «" + field + "» обязательно для заполнения");
        }
        if (v.length() < min || v.length() > max) {
            throw new InvalidRequestException("Длина поля «" + field + "» должна быть от " + min + " до " + max
                    + " символов");
        }
        return v;
    }

    public static String optionalText(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.strip();
        if (v.length() > max) {
            throw new InvalidRequestException("Длина поля «" + field + "» не должна превышать " + max + " символов");
        }
        return v;
    }

    public static String email(String value) {
        String v = text(value, "Адрес электронной почты", 3, 128);
        if (!EMAIL.matcher(v).matches()) {
            throw new InvalidRequestException("Некорректный формат адреса электронной почты");
        }
        return v;
    }

    public static String password(String value) {
        if (value == null || value.length() < 6 || value.length() > 255) {
            throw new InvalidRequestException("Длина пароля должна быть от 6 до 255 символов");
        }
        return value;
    }

    public static int intInRange(Integer value, String field, int min, int max) {
        if (value == null) {
            throw new InvalidRequestException("Поле «" + field + "» обязательно для заполнения");
        }
        if (value < min || value > max) {
            throw new InvalidRequestException("Поле «" + field + "» должно быть в диапазоне от " + min + " до " + max);
        }
        return value;
    }

    public static <T> T required(T value, String field) {
        if (value == null) {
            throw new InvalidRequestException("Поле «" + field + "» обязательно для заполнения");
        }
        return value;
    }


    public static void cs2Score(int a, int b) {
        if (a == b) {
            throw new InvalidRequestException("Ничьих в CS2 не бывает: у одной из команд должно быть больше раундов");
        }
        int win = Math.max(a, b);
        int lose = Math.min(a, b);
        boolean regulation = win == 13 && lose <= 11;
        boolean overtime = win >= 16 && (win - 13) % 3 == 0 && lose >= win - 4 && lose <= win - 2;
        if (!regulation && !overtime) {
            throw new InvalidRequestException("Счёт " + a + ":" + b + " невозможен в CS2: до 13 (проигравший 0-11), "
                    + "либо овертайм 16:12-16:14, 19:15-19:17 и т. д.");
        }
    }
}
