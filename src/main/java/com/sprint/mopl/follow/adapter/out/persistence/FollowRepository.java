package com.sprint.mopl.follow.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.follow.domain.Follow;

public interface FollowRepository extends JpaRepository<Follow, UUID>, FollowQueryRepository {
}
