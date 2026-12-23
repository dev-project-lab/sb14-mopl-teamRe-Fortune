package com.sprint.mopl.watchsession.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "watch_sessions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WatchSession extends BaseEntity {

    public static WatchSession create() {
        return new WatchSession();
    }
}
