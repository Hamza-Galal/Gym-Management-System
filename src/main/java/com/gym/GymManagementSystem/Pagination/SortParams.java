package com.gym.GymManagementSystem.Pagination;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;

import com.gym.GymManagementSystem.Exception.ValidationException;

public final class SortParams {
 private SortParams() {}

    public static Sort parse(String raw, Map<String, List<Sort.Order>> allowed, Sort fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw new ValidationException("Invalid sort '" + raw + "'. Use field,direction");
        }

        String field = parts[0].trim();
        List<Sort.Order> orders = allowed.get(field);
        if (orders == null) {
            throw new ValidationException("Cannot sort by '" + field + "'. Allowed fields: "
                    + String.join(", ", allowed.keySet().stream().sorted().toList()));
        }

        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            direction = Sort.Direction.fromOptionalString(parts[1].trim())
                    .orElseThrow(() -> new ValidationException(
                            "Invalid sort direction '" + parts[1] + "'. Use asc or desc"));
        }

        Sort.Direction chosen = direction;
        return Sort.by(orders.stream().map(order -> order.with(chosen)).toList())
                .and(Sort.by("id"));
    }
}
