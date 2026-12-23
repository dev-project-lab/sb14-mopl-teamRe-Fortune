package com.sprint.mopl.playlist.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.playlist.domain.Playlist;

public interface PlaylistRepository extends JpaRepository<Playlist, UUID>, PlaylistQueryRepository {
}
