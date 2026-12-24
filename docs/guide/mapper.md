---
title: Mapper (MapStruct)
---
# Mapper로 Entity를 DTO로 바꾸기

`ReviewMapper`에 메서드 이름만 적으면 바꾸는 코드는 MapStruct가 만들어 줍니다. 빠뜨린 필드가 있으면 컴파일이 실패해 바로 알 수 있습니다.
{: .lead}

Service는 Entity를 밖으로 돌려주지 않습니다. 그래서 저장하거나 조회한 `Review`를 `ReviewDto`로 바꿔 돌려줍니다. 필드를 하나씩 옮겨 적는 이 일을 Mapper가 맡습니다.

아래 코드는 실제로 컴파일해 본 예시입니다. 저장소에는 도메인마다 빈 Mapper가 이미 있으니 메서드만 추가합니다.

## 1. 메서드 적기

```java
@Mapper(config = GlobalMapperConfig.class) // 이미 붙어 있다. 지우지 않는다
public interface ReviewMapper {

    ReviewDto toDto(Review review, UserSummary author);
}
```

받는 값과 돌려줄 값만 적습니다. MapStruct는 **이름이 같은 필드끼리** 옮깁니다.

| `ReviewDto`의 필드 | 가져오는 곳 |
| --- | --- |
| `id`, `contentId`, `text` | `review`의 같은 이름 |
| `rating` | `review.rating`. `BigDecimal`을 `Double`로 바꿔 줍니다 |
| `author` | 함께 넘긴 `author` |

`ReviewDto`에 없는 `userId` 같은 필드는 옮기지 않고 넘어갑니다.

## 2. Service에서 부르기

구현 클래스는 컴파일할 때 생기고 Spring에 자동으로 등록됩니다. 다른 Bean처럼 주입받아 씁니다.

```java
private final ReviewMapper reviewMapper;

return reviewMapper.toDto(review, author);
```

전체 흐름은 [Service와 예외 처리](logic.html)의 리뷰 등록 예시에 있습니다.

## 이름이 다르면

`@Mapping`으로 알려 줍니다. `target`은 채울 필드, `source`는 가져올 필드입니다.

```java
@Mapper(config = GlobalMapperConfig.class)
public interface UserMapper {

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "profileImageUrl", ignore = true)
    UserSummary toSummary(User user);
}
```

- `User`의 `id`를 `UserSummary`의 `userId`에 넣습니다.
- `ignore = true`는 일부러 비워 둔다는 뜻이고 값은 `null`이 됩니다. 프로필 이미지 주소를 만드는 방법은 아직 정하지 않아 비워 두었습니다.

## 컴파일이 실패하면

DTO에는 있는데 가져올 곳이 없는 필드가 있으면 이렇게 나옵니다. `toDto`에서 `author`를 빼 본 화면입니다.

{% include shot.html src="img/mapper-fail.png" size="1444x478" alt="ReviewMapper.java 13번째 줄에서 Unmapped target property author 오류가 나고 빌드가 실패한 터미널" caption="실제로 실행한 출력입니다. 앞쪽 경로 등은 ...로 줄였습니다." pins="81,42.7" %}

1. 고칠 파일과 줄 번호, 채우지 못한 필드 이름이 차례로 나옵니다. 여기서는 `author`입니다.

| 이 메시지가 보이면 | 이렇게 고칩니다 |
| --- | --- |
| `Unmapped target property: "author"` | 가져올 값을 메서드에 넘기거나, 이름이 다르면 `@Mapping`을 적습니다 |
| `No property named "idd" exists` | `source`에 적은 이름이 틀렸습니다. 비슷한 이름도 함께 알려 줍니다 |
| `Several possible source properties` | 넘긴 값 두 개에 같은 이름의 필드가 있습니다. `source = "review.id"`처럼 어느 쪽인지 적습니다 |

오류를 없애려고 `ignore = true`를 붙이면 FE에 `null`이 나갑니다. 정말 비워도 되는 필드에만 씁니다.

<details markdown="1">
<summary>왜 직접 옮겨 적지 않나요?</summary>

직접 적으면 DTO에 필드를 추가하고 옮기는 것을 잊어도 앱이 그대로 켜지고, FE에는 `null`이 나갑니다. 우리 `GlobalMapperConfig`는 이런 필드를 컴파일 오류로 만들도록 설정되어 있습니다.
</details>

<details markdown="1">
<summary>만들어진 코드를 보고 싶어요</summary>

컴파일한 뒤 아래 폴더에서 `ReviewMapperImpl`을 엽니다. 컴파일할 때마다 새로 만들어지므로 고치거나 커밋하지 않습니다.

```text
build/generated/sources/annotationProcessor/java/main
```
{: data-name="폴더"}
</details>

<details markdown="1">
<summary>Request를 Command로 바꿀 때도 쓰나요?</summary>

아니요. `UserCreateRequest`에 `toCommand()`를 두고 직접 바꿉니다. Mapper는 `application`에 있어서 `adapter`의 `Request`를 가져다 쓰지 않습니다. 예시는 [API 만들기](api.html)에 있습니다.
</details>

다음은 [DB 바꾸기](db.html)입니다.
