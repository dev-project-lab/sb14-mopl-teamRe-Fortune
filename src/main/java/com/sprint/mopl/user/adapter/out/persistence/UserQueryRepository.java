package com.sprint.mopl.user.adapter.out.persistence;

import java.util.List;
import java.util.UUID;

import com.sprint.mopl.common.pagination.SortDirection;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserRole;
import com.sprint.mopl.user.domain.UserSortBy;

public interface UserQueryRepository {
    List<User> searchUsers(
        String keyword, String lastSortValue, UUID lastId,
        Boolean locked, UserRole role, int limit,
        SortDirection sortDirection, UserSortBy sortBy
    );

    Long countByCondition(
        String keyword, String lastSortValue, UUID lastId,
        Boolean locked, UserRole role
    );
}
