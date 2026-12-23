package com.sprint.mopl.playlist.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "playlist_contents")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlaylistContent extends BaseEntity {

    public static PlaylistContent create() {
        return new PlaylistContent();
    }
}
