package com.sprint.mopl.users.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.users.domain.Users;

public interface UsersRepository extends JpaRepository<Users, UUID>, UsersQueryRepository {
}
