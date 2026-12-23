package com.sprint.mopl.playlist.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.playlist.application.service.PlaylistFacade;

/**
 * 플레이리스트 API 컨트롤러. PlaylistFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/playlists")
public class PlaylistController implements PlaylistApi {

    private final PlaylistFacade playlistFacade;
}
