package com.gym.GymManagementSystem.Pagination;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record PaginationParams(int page , int size) {
    public Pageable toPageable(Sort sort) {
        int safePage = Math.min(page, Integer.MAX_VALUE / size);
        return PageRequest.of(safePage, size, sort);
    }
}
