package com.gym.GymManagementSystem.Pagination;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.gym.GymManagementSystem.Exception.ValidationException;

@Component
public class PaginationValidator {
    @Value("${gym.pagination.default-size:10}")
    private int defaultSize;

    @Value("${gym.pagination.max-size:100}")
    private int maxSize;

    public PaginationParams validate(Integer page, Integer size) {
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? defaultSize : size;

        if (pageNumber < 0) {
            throw new ValidationException("Page must not be negative!");
        }
        if (pageSize <= 0 || pageSize > maxSize) {
            throw new ValidationException("Size must be between 1 and " + maxSize + "!");
        }
        return new PaginationParams(pageNumber, pageSize);
    }
}
