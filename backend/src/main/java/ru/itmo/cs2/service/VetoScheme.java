package ru.itmo.cs2.service;

import ru.itmo.cs2.exception.InvalidRequestException;

import java.util.ArrayList;
import java.util.List;


public final class VetoScheme {

    public static final String STANDARD_CS2 = "standard_cs2";
    public static final String BAN = "ban";
    public static final String PICK = "pick";

    private VetoScheme() {
    }


    public record Step(String team, String action) {
    }


    public static List<Step> build(int bestOf, int poolSize) {
        List<Step> steps = new ArrayList<>();
        if (bestOf == 1) {
            if (poolSize < 2) {
                throw new InvalidRequestException("В пуле должно быть не менее двух карт");
            }
            addBans(steps, poolSize - 1, 0);
        } else {
            throw new InvalidRequestException("Вето поддерживается только для матчей BO1");
        }
        return steps;
    }

    private static void addBans(List<Step> steps, int count, int firstTurnIndex) {
        for (int i = 0; i < count; i++) {
            steps.add(new Step((firstTurnIndex + i) % 2 == 0 ? "A" : "B", BAN));
        }
    }
}
