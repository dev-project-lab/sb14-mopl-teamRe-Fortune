package com.sprint.mopl.watchsession.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.watchsession.domain.WatchSession;

public interface WatchSessionRepository extends JpaRepository<WatchSession, UUID>, WatchSessionQueryRepository {
}
