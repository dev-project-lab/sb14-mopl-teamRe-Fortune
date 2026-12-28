package com.sprint.mopl.content.adapter.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.content.domain.ContentTag;

public interface ContentTagRepository extends JpaRepository<ContentTag, UUID> {

    List<ContentTag> findAllByContentIdInOrderByIdAsc(Collection<UUID> contentIds);
}
