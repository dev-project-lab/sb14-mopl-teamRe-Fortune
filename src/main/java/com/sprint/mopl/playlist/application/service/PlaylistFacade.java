package com.sprint.mopl.playlist.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Playlist 유스케이스의 진입점.
 * PlaylistService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class PlaylistFacade {

    private final PlaylistService playlistService;
}
