---
title: Entity 만들기
---
# Entity 만들기

Entity 파일은 빈 틀로 이미 있습니다. [ERD](../erd/)를 보고 필드를 채운 뒤, 만들기는 `create()`로, 고치기는 뜻이 드러나는 메서드로만 합니다.
{: .lead}

아래 코드는 실제 테이블과 맞춰 실행해 본 예시입니다. 저장소에는 아직 없습니다.

## 1. 필드 채우기

```java
@Entity
@Getter // @Setter는 쓰지 않는다
@Table(name = "follows")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA만 쓰는 생성자
public class Follow extends BaseEntity { // id, createdAt, updatedAt이 들어 있다

    @Column(nullable = false)
    private UUID followeeId; // 팔로우 받는 사람

    @Column(nullable = false)
    private UUID followerId; // 팔로우하는 사람

    public static Follow create(UUID followeeId, UUID followerId) {
        Follow follow = new Follow();
        follow.followeeId = followeeId;
        follow.followerId = followerId;
        return follow;
    }
}
```

필드 이름은 컬럼 이름을 낙타 표기로 바꾼 것입니다. `followee_id`는 `followeeId`가 됩니다.

| DB 타입 | 자바 타입 |
| --- | --- |
| `UUID` | `UUID` |
| `VARCHAR(100)` | `String`과 `@Column(length = 100)` |
| `TEXT` | `String` |
| `INTEGER`, `BIGINT` | `int`, `long` |
| `NUMERIC(2, 1)` | `BigDecimal`과 `@Column(precision = 2, scale = 1)` |
| `BOOLEAN` | `boolean` |
| `NOT NULL` | `@Column(nullable = false)`. `int`, `long`, `boolean`에는 적지 않아도 됩니다 |
| `TIMESTAMPTZ` | `Instant` |
| 정해진 값만 받는 `VARCHAR` | enum과 `@Enumerated(EnumType.STRING)` |

`NOT NULL`이 없는 숫자와 참거짓은 `Integer`, `Boolean`처럼 `null`을 담을 수 있는 타입을 씁니다.

## 2. 다른 도메인은 id로 가리키기

`Follow`에 `User`를 넣지 않고 `UUID followeeId`를 넣었습니다. `@ManyToOne User`로 쓰면 `follow`가 `user`의 Entity까지 읽고 고칠 수 있게 되어 도메인을 나눈 의미가 없어집니다.

이름처럼 `User`의 값이 필요하면 Facade에서 [`UserReader`](ports.html)로 가져옵니다. 빌드가 잡지 못하는 약속이라 리뷰에서 확인합니다.

## 3. 값 고치기

Entity에 무엇을 하는지 드러나는 메서드를 만듭니다.

```java
// Playlist
public void update(String title, String description) {
    if (title != null) { // 보내지 않은 값은 그대로 둔다
        this.title = title;
    }
    if (description != null) {
        this.description = description;
    }
}

public boolean isOwnedBy(UUID userId) {
    return ownerId.equals(userId);
}
```

Service는 조회해서 부르기만 합니다. **`save()`는 부르지 않습니다.** `@Transactional` 안에서 조회한 Entity는 바뀐 값을 JPA가 알아채서 끝날 때 UPDATE를 보냅니다.

```java
// PlaylistService
@Transactional
public PlaylistDto update(PlaylistUpdateCommand command, UserSummary owner) {
    Playlist playlist = getPlaylist(command.playlistId());
    if (!playlist.isOwnedBy(owner.userId())) {
        throw new MoplException(PlaylistErrorCode.PLAYLIST_NOT_OWNED,
            Map.of("playlistId", command.playlistId()));
    }
    playlist.update(command.title(), command.description());
    playlistRepository.flush(); // 응답에 updatedAt을 넣을 때만 필요하다
    ...
}
```

여러 사람이 동시에 바꾸는 숫자는 이렇게 고치지 않습니다. [트랜잭션과 동시 요청](tx.html#동시-요청-1-숫자-더하기)의 방법을 씁니다.

## 자주 틀리는 것

| 이런 일이 생기면 | 이유와 고치는 법 |
| --- | --- |
| `create()` 뒤에 `getId()`가 `null`이다 | id는 `save()`할 때 생깁니다. 저장한 뒤에 씁니다 |
| 고쳤는데 응답의 `updatedAt`이 예전 값이다 | `updatedAt`은 UPDATE를 보낼 때 바뀝니다. 응답을 만들기 전에 `flush()`를 부릅니다 |
| SQL에 `DEFAULT`가 있는데 `null`이라며 저장이 실패한다 | JPA가 모든 컬럼에 값을 넣어 `DEFAULT`가 쓰이지 않습니다. 필드에 처음 값을 적습니다. 예: `BigDecimal ratingSum = BigDecimal.ZERO` |
| `missing column`이 나오며 앱이 안 켜진다 | SQL과 이름이 다릅니다. [DB 바꾸기](db.html#앱이-안-켜진다면)를 봅니다 |

<details markdown="1">
<summary>콘텐츠 종류(ContentType)는 @Enumerated로 안 돼요</summary>

DB에는 `tvSeries`로 저장하는데 `@Enumerated(EnumType.STRING)`은 `TV_SERIES`를 넣어서 `CHECK` 제약에 걸립니다. 바꿔 주는 클래스를 `content/domain`에 만듭니다.

```java
@Converter
public class ContentTypeConverter implements AttributeConverter<ContentType, String> {

    @Override
    public String convertToDatabaseColumn(ContentType type) {
        return type == null ? null : type.getValue();
    }

    @Override
    public ContentType convertToEntityAttribute(String value) {
        return value == null ? null : ContentType.from(value);
    }
}
```

```java
// Content
@Convert(converter = ContentTypeConverter.class)
@Column(nullable = false, length = 20)
private ContentType type;
```
</details>

<details markdown="1">
<summary>같은 도메인 안의 Entity끼리는요?</summary>

`Playlist`와 `PlaylistContent`처럼 한 도메인 안에 있을 때의 규칙은 아직 정하지 않았습니다. id로 가리키면 위의 방법을 그대로 쓸 수 있습니다. `@ManyToOne`을 쓴다면 기본값이 바로 함께 읽는 방식이므로 `fetch = FetchType.LAZY`를 붙입니다.
</details>

다음은 [Repository와 QueryDSL](repository.html)입니다.
