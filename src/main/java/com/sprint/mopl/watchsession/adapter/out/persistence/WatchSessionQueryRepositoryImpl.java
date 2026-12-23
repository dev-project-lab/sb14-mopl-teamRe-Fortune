package com.sprint.mopl.watchsession.adapter.out.persistence;

import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class WatchSessionQueryRepositoryImpl implements WatchSessionQueryRepository {

    private final JPAQueryFactory queryFactory;
}
