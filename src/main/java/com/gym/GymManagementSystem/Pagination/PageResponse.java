package com.gym.GymManagementSystem.Pagination;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
       public static <E, T> PageResponse<T> from(Page<E> result, PaginationParams params, Function<E, T> mapper) {
        return new PageResponse<>(
                result.getContent().stream().map(mapper).toList(),
                params.page(),
                params.size(),
                result.getTotalElements(),
                result.getTotalPages());
    }
}
