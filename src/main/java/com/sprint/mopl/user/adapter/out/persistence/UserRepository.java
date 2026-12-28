package com.sprint.mopl.user.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.user.domain.User;

public interface UserRepository extends JpaRepository<User, UUID>, UserQueryRepository {
    boolean existsByEmail(String email);
}
