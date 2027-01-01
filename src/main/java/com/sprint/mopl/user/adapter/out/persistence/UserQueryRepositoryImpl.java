package com.sprint.mopl.user.adapter.out.persistence;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpressionBase;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.common.pagination.SortDirection;
import com.sprint.mopl.user.domain.QUser;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;
import com.sprint.mopl.user.domain.UserRole;
import com.sprint.mopl.user.domain.UserSortBy;

@RequiredArgsConstructor
public class UserQueryRepositoryImpl implements UserQueryRepository {

    private final JPAQueryFactory queryFactory;
    private final QUser qUser = QUser.user;

    @Override
    public List<User> searchUsers(
        String keyword, String lastSortValue, UUID lastId,
        Boolean locked, UserRole role, int limit,
        SortDirection sortDirection, UserSortBy sortBy
    ) {
        return queryFactory
            .selectFrom(qUser)
            .where(
                this.lockedEq(locked),
                this.roleEq(role),
                this.keywordContains(keyword),
                this.cursorCondition(sortDirection, sortBy, lastSortValue, lastId)
            )
            .orderBy(this.createOrderSpecifiers(sortBy, sortDirection))
            .limit(limit + 1)
            .fetch();
    }

    @Override
    public Long countByCondition(
        String keyword, String lastSortValue,
        UUID lastId, Boolean locked, UserRole role
    ) {
        return queryFactory
            .select(qUser.count())
            .from(qUser)
            .where(
                this.lockedEq(locked),
                this.roleEq(role),
                this.keywordContains(keyword)
            ).fetchOne();
    }

    // 조건1. 키워드 포함 검색
    private BooleanExpression keywordContains(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }

        return this.qUser.email.containsIgnoreCase(keyword);
    }

    // 조건2. 권한 일치
    private BooleanExpression roleEq(UserRole role) {
        return role == null ? null : qUser.role.eq(role);
    }

    // 조건3. 잠금 여부 일치
    private BooleanExpression lockedEq(Boolean isLocked) {
        return isLocked == null ? null : qUser.locked.eq(isLocked);
    }

    // 조건4. 커서 기준 다음 데이터 조회 조건
    private BooleanExpression cursorCondition(
        SortDirection direction, UserSortBy sortBy,
        String lastSortValue, UUID lastId
    ) {
        if (lastSortValue == null || lastId == null) {
            return null;
        }
        boolean isDesc = this.getOrder(direction).equals(Order.DESC);

        return switch (sortBy) {
            case NAME -> isDesc
                ? qUser.name.lt(lastSortValue).or(qUser.name.eq(lastSortValue).and(qUser.id.lt(lastId)))
                : qUser.name.gt(lastSortValue).or(qUser.name.eq(lastSortValue).and(qUser.id.gt(lastId)));
            case EMAIL -> isDesc
                ? qUser.email.lt(lastSortValue).or(qUser.email.eq(lastSortValue).and(qUser.id.lt(lastId)))
                : qUser.email.gt(lastSortValue).or(qUser.email.eq(lastSortValue).and(qUser.id.gt(lastId)));
            case ROLE -> {
                UserRole role = UserRole.from(lastSortValue);
                yield isDesc
                    ? qUser.role.lt(role).or(qUser.role.eq(role).and(qUser.id.lt(lastId)))
                    : qUser.role.gt(role).or(qUser.role.eq(role).and(qUser.id.gt(lastId)));
            }
            case LOCKED -> {
                boolean locked = this.parseLocked(lastSortValue);
                yield isDesc
                    ? qUser.locked.lt(locked).or(qUser.locked.eq(locked).and(qUser.id.lt(lastId)))
                    : qUser.locked.gt(locked).or(qUser.locked.eq(locked).and(qUser.id.gt(lastId)));
            }
            case CREATED_AT -> {
                Instant createdAt = this.parseCreatedAt(lastSortValue);
                yield isDesc
                    ? qUser.createdAt.lt(createdAt).or(qUser.createdAt.eq(createdAt).and(qUser.id.lt(lastId)))
                    : qUser.createdAt.gt(createdAt).or(qUser.createdAt.eq(createdAt).and(qUser.id.gt(lastId)));
            }
        };
    }

    // 정렬 기준 및 방향에 따른 정렬 조건 생성
    private OrderSpecifier<?>[] createOrderSpecifiers(UserSortBy sortBy, SortDirection direction) {
        ComparableExpressionBase<?> target = sortField(sortBy);
        Order order = this.getOrder(direction);

        return new OrderSpecifier<?>[] {
            new OrderSpecifier<>(order, target),
            new OrderSpecifier<>(order, qUser.id)
        };
    }

    // 정렬 기준에 따른 정렬 대상 필드 반환
    private ComparableExpressionBase<?> sortField(UserSortBy sortBy) {
        return switch (sortBy) {
            case NAME -> qUser.name;
            case EMAIL -> qUser.email;
            case ROLE -> qUser.role;
            case LOCKED -> qUser.locked;
            case CREATED_AT -> qUser.createdAt;
        };
    }

    // 정렬 방향에 따른 오름차순/내림차순 결정
    private Order getOrder(SortDirection direction) {
        return direction == SortDirection.DESCENDING ? Order.DESC : Order.ASC;
    }

    // Instant 커서 값 변환 및 예외 처리
    private Instant parseCreatedAt(String cursor) {
        try {
            return Instant.parse(cursor);
        } catch (DateTimeParseException exception) {
            throw new MoplException(UserErrorCode.USER_INVALID_CURSOR,
                Map.of("cursor", cursor, "sortBy", "createdAt"), exception);
        }
    }

    // boolean 커서 값 변환 및 예외 처리
    private boolean parseLocked(String cursor) {
        if (!cursor.equals("true") && !cursor.equals("false")) {
            throw new MoplException(UserErrorCode.USER_INVALID_CURSOR,
                Map.of("cursor", cursor, "sortBy", "isLocked"));
        }
        return Boolean.parseBoolean(cursor);
    }
}
