package com.gym.GymManagementSystem.Pagination;

import java.util.Locale;

public final class SearchText {
    private SearchText() {}

    public static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public static String containsPattern(String value) {
        String escaped = normalize(value)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
