package com.sprint.mopl.common.dto;

import java.util.List;
import java.util.UUID;

import org.hibernate.query.SortDirection;

public record CursorResponse<T>(
    List<T> data,
    String nextCursor,
    UUID nextIdAfter,
    boolean hasNext,
    long totalCount,
    String sortBy,
    SortDirection sortDirection
) {
}
