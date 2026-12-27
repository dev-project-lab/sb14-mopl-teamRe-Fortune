---
title: Repository와 QueryDSL
---
# Repository와 QueryDSL

간단한 조회는 메서드 이름만 적고, 조건이 바뀌는 목록은 QueryDSL로 씁니다. Service는 `ReviewRepository` 하나만 주입받으면 둘 다 쓸 수 있습니다.
{: .lead}

| 파일 | 담는 것 |
| --- | --- |
| `ReviewRepository` | 이름으로 만드는 조회, `@Query`로 쓰는 UPDATE |
| `ReviewQueryRepository` | QueryDSL로 만들 메서드의 이름 |
| `ReviewQueryRepositoryImpl` | QueryDSL 코드 |

세 파일은 `adapter/out/persistence`에 빈 틀로 있습니다. 아래 코드는 실제로 실행해 본 예시입니다.

## 간단한 조회

이름을 규칙대로 지으면 Spring이 SQL을 만듭니다.

```java
public interface FollowRepository
    extends JpaRepository<Follow, UUID>, FollowQueryRepository {

    Optional<Follow> findByFolloweeIdAndFollowerId(UUID followeeId, UUID followerId);

    boolean existsByFolloweeIdAndFollowerId(UUID followeeId, UUID followerId);

    long countByFolloweeId(UUID followeeId);
}
```

`findById`, `findAllById`, `save`, `delete`는 적지 않아도 이미 있습니다.

Repository는 예외를 던지지 않습니다. 없을 때 어떻게 할지는 Service가 정합니다.

```java
// PlaylistService
private Playlist getPlaylist(UUID playlistId) { // Entity를 돌려주므로 private
    return playlistRepository.findById(playlistId)
        .orElseThrow(() -> new MoplException(
            PlaylistErrorCode.PLAYLIST_NOT_FOUND, Map.of("playlistId", playlistId)));
}
```

## 목록 조회: QueryDSL

콘텐츠의 리뷰를 최신순으로 한 페이지씩 가져옵니다.

```java
// ReviewQueryRepositoryImpl
@Override
public List<Review> findPage(ReviewSearchQuery query) {
    return queryFactory.selectFrom(review)
        .where(contentIdEq(query.contentId()), beforeCursor(query))
        .orderBy(review.createdAt.desc(), review.id.desc())
        .limit(query.limit() + 1L) // 다음 페이지가 있는지 보려고 하나 더
        .fetch();
}

private BooleanExpression contentIdEq(UUID contentId) {
    return contentId == null ? null : review.contentId.eq(contentId);
}

private BooleanExpression beforeCursor(ReviewSearchQuery query) {
    if (query.cursor() == null) {
        return null; // 첫 페이지
    }
    BooleanExpression older = review.createdAt.lt(query.cursor());
    if (query.idAfter() == null) {
        return older; // idAfter는 빠질 수 있다
    }
    return older.or(review.createdAt.eq(query.cursor())
        .and(review.id.lt(query.idAfter()))); // 시각이 같으면 id로 가른다
}
```

- 조건 메서드가 `null`을 돌려주면 그 조건은 빠집니다. 그래서 `if`로 쿼리를 여러 개 만들지 않아도 됩니다.
- `review`는 컴파일할 때 생기는 `QReview.review`입니다. 빨간 줄이 보이면 `./gradlew compileJava`를 한 번 실행합니다.
- 정렬에는 항상 `id`를 덧붙입니다. 시각이 같은 행이 다음 페이지에서 빠지거나 겹치지 않습니다.

`totalCount`에 넣을 개수는 커서를 빼고 셉니다.

```java
@Override
public long countByQuery(ReviewSearchQuery query) {
    Long count = queryFactory.select(review.count())
        .from(review)
        .where(contentIdEq(query.contentId()))
        .fetchOne();
    return count == null ? 0 : count;
}
```

<details markdown="1">
<summary>가져온 목록을 CursorResponse로 만들기</summary>

하나 더 가져온 행은 응답에서 빼고, 다른 도메인의 값은 Facade가 채웁니다. 규칙을 지키는 한 가지 방법이고, 팀이 정한 양식은 아닙니다. `ReviewRow`는 작성자 대신 `userId`를 담으려고 새로 만든 record입니다.

```java
// ReviewService: 작성자 이름은 user에 있으므로 userId까지만 담는다
public CursorResponse<ReviewRow> search(ReviewSearchQuery query) {
    List<Review> found = reviewRepository.findPage(query);
    boolean hasNext = found.size() > query.limit();
    List<Review> page = hasNext ? found.subList(0, query.limit()) : found;
    Review last = hasNext ? page.get(page.size() - 1) : null;
    return new CursorResponse<>(
        page.stream().map(reviewMapper::toRow).toList(),
        hasNext ? last.getCreatedAt().toString() : null,
        hasNext ? last.getId() : null,
        hasNext, reviewRepository.countByQuery(query),
        "createdAt", SortDirection.DESCENDING);
}
```

```java
// ReviewFacade: 작성자를 한 번에 가져와 채운다
public CursorResponse<ReviewDto> search(ReviewSearchQuery query) {
    CursorResponse<ReviewRow> page = reviewService.search(query);
    Set<UUID> userIds = page.data().stream()
        .map(ReviewRow::userId).collect(Collectors.toSet());
    Map<UUID, UserSummary> authors = userReader.getSummaries(userIds);
    List<ReviewDto> data = page.data().stream()
        .map(row -> row.toDto(authors.get(row.userId()))).toList();
    return new CursorResponse<>(data, page.nextCursor(), page.nextIdAfter(),
        page.hasNext(), page.totalCount(), page.sortBy(), page.sortDirection());
}
```

마지막 행의 `createdAt`과 `id`가 다음 요청의 `cursor`와 `idAfter`가 됩니다. `cursor`는 글자로 오므로 `Request`의 `toQuery()`에서 `Instant`로 바꿔 넘깁니다. 형식이 틀렸을 때의 처리는 [API 만들기](api.html)의 "목록 조회와 커서 페이지"에 있습니다.
</details>

## 조회가 여러 번 나갈 때 (N+1)

리뷰 5개의 작성자 이름을 가져오는 두 방법의 실제 로그입니다.

{% include shot.html src="img/repository-n1.png" size="1444x442" alt="반복문으로 부르면 users를 조회하는 select가 다섯 번, 한 번에 부르면 where id in으로 한 번 나온 로그" caption="실제로 실행한 출력입니다. 앞쪽 시각 등과 컬럼은 ...로 줄였습니다." pins="82,46.8;95.6,87.4" %}

1. 반복문 안에서 `getSummary`를 부르면 리뷰 수만큼 조회합니다. 한 페이지가 50개면 50번입니다.
2. id를 모아 `getSummaries`를 한 번 부르면 조회도 한 번입니다.

```java
// UserService
@Override
public Map<UUID, UserSummary> getSummaries(Set<UUID> userIds) {
    return userRepository.findAllById(userIds).stream()
        .map(userMapper::toSummary)
        .collect(Collectors.toMap(UserSummary::userId, Function.identity()));
}
```

로컬에서 앱을 켜면 실행한 SQL이 콘솔에 모두 나옵니다. 목록 API를 만들면 한 번 불러 보고 같은 `select`가 반복되는지 확인합니다.

## 자주 틀리는 것

| 이런 일이 생기면 | 이렇게 고칩니다 |
| --- | --- |
| QueryDSL 메서드를 추가했더니 앱이 안 켜진다 | 구현 클래스 이름이 `ReviewQueryRepositoryImpl`인지 봅니다. `Impl`로 끝나야 Spring이 찾습니다 |
| `findAll()`로 가져와 자바에서 거른다 | 데이터가 늘면 느려집니다. 조건을 `where`에 넣습니다 |
| 다음 페이지에 같은 행이 또 나온다 | `orderBy`와 커서 조건의 기준이 같은지, `id`까지 비교하는지 봅니다 |

숫자를 더하는 UPDATE는 [트랜잭션과 동시 요청](tx.html#동시-요청-1-숫자-더하기)에 있습니다. 다음은 [Mapper](mapper.html)입니다.
