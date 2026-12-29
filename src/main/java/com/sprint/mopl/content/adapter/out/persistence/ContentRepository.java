package com.sprint.mopl.content.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.sprint.mopl.content.domain.Content;

public interface ContentRepository extends JpaRepository<Content, UUID>, ContentQueryRepository {

    // 같은 콘텐츠를 동시에 수정하지 못하게 잠근다. 잠금은 트랜잭션이 끝나면 풀린다
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Content c where c.id = :contentId")
    Optional<Content> findByIdForUpdate(@Param("contentId") UUID contentId);
}
