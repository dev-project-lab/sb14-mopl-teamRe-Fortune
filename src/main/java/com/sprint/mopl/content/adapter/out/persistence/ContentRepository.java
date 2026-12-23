package com.sprint.mopl.content.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.content.domain.Content;

public interface ContentRepository extends JpaRepository<Content, UUID>, ContentQueryRepository {
}
