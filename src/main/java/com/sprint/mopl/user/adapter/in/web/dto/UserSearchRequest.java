package com.sprint.mopl.user.adapter.in.web.dto;

import java.util.UUID;

import org.springframework.web.bind.annotation.BindParam;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import com.sprint.mopl.common.pagination.SortDirection;
import com.sprint.mopl.user.application.dto.UserSearchCommand;

public record UserSearchRequest(
    @Parameter(name = "emailLike", description = "이메일 검색어")
    @BindParam("emailLike")
    String keyword,

    @Parameter(name = "roleEqual", description = "권한",
        schema = @Schema(allowableValues = {"USER", "ADMIN"}))
    @BindParam("roleEqual")
    String role,

    @Schema(description = "잠금 상태")
    Boolean isLocked,

    @Parameter(name = "cursor", description = "이전 응답의 nextCursor")
    @BindParam("cursor")
    String lastSortValue,

    @Parameter(name = "idAfter", description = "이전 응답의 nextIdAfter")
    @BindParam("idAfter")
    UUID lastId,

    @Schema(description = "한 번에 조회할 개수")
    @NotNull(message = "조회 개수는 필수입니다.")
    @Min(value = 1, message = "조회 개수는 1 이상이어야 합니다.")
    Integer limit,

    @Schema(description = "정렬 방향")
    @NotNull(message = "정렬 방향은 필수입니다.")
    SortDirection sortDirection,

    @Schema(description = "정렬 기준", allowableValues = {"name", "email", "createdAt", "isLocked", "role"})
    @NotNull(message = "정렬 기준은 필수입니다.")
    String sortBy
) {

    public UserSearchCommand toCommand(UUID principalId) {
        return UserSearchCommand.of(
            principalId, keyword, role, isLocked, lastSortValue, lastId, limit, sortDirection, sortBy
        );
    }
}
