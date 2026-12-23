package com.gym.GymManagementSystem.Pagination;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

public final class SortWhiteLists {
    private SortWhiteLists() {}

    public static final Map<String, List<Sort.Order>> TRAINERS = Map.of(
            "name", List.of(text("user.firstName"), text("user.lastName")),
            "experience", List.of(Sort.Order.asc("experienceYears")),
            "sessionFee", List.of(Sort.Order.asc("sessionFee")));

    public static final Map<String, List<Sort.Order>> MEMBERS = Map.of(
            "name", List.of(text("user.firstName"), text("user.lastName")),
            "email", List.of(text("user.email")),
            "createdAt", List.of(Sort.Order.asc("createdAt")));

    public static final Map<String, List<Sort.Order>> SESSIONS = Map.of(
            "startTime", List.of(Sort.Order.asc("startTime")),
            "createdAt", List.of(Sort.Order.asc("createdAt")),
            "status", List.of(Sort.Order.asc("status")));

    private static Sort.Order text(String property) {
        return Sort.Order.asc(property).ignoreCase();
    }
}
