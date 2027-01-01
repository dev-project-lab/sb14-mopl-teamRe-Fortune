package com.sprint.mopl.user.application.dto;

import java.util.UUID;

import com.sprint.mopl.common.pagination.SortDirection;

public record UserSearchCommand(
    UUID principalId,
    String keyword,
    String role,
    Boolean isLocked,
    String lastSortValue,
    UUID lastId,
    int limit,
    SortDirection sortDirection,
    String sortBy
) {
    public static UserSearchCommand of(
        UUID principalId,
        String keyword,
        String role,
        Boolean isLocked,
        String lastSortValue,
        UUID lastId,
        int limit,
        SortDirection sortDirection,
        String sortBy
    ) {
        return new UserSearchCommand(
            principalId, keyword, role, isLocked, lastSortValue, lastId, limit, sortDirection, sortBy
        );
    }
}
