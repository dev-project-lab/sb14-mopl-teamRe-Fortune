package com.sprint.mopl.playlist.application.service;

import org.springframework.stereotype.Service;

import com.sprint.mopl.playlist.application.port.in.PlaylistReader;
import com.sprint.mopl.playlist.application.port.in.PlaylistWriter;

/**
 * Playlist 도메인 서비스.
 * 입력을 완전한 Playlist Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 PlaylistReader, PlaylistWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Service
public class PlaylistService implements PlaylistReader, PlaylistWriter {
}
