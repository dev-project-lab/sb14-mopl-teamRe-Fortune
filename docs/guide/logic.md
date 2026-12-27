---
title: Service와 예외 처리
---
# Service와 예외 처리

다른 도메인이 필요한 일은 Facade에, 내 도메인의 규칙과 저장은 Service에 씁니다. 잘못된 상황에서는 `MoplException`을 던지면 응답까지 자동으로 만들어집니다.
{: .lead}

리뷰를 등록하면서 콘텐츠의 평점도 함께 올리는 예시입니다. 저장소에는 아직 없고, 실제로 실행해 확인한 코드입니다.

```java
@Component
@RequiredArgsConstructor
public class ReviewFacade {

    private final ReviewService reviewService;                // 내 도메인
    private final UserReader userReader;                      // 다른 도메인에서 읽기
    private final ContentRatingUpdater contentRatingUpdater;  // 다른 도메인에 쓰기

    @Transactional // 두 도메인에 함께 쓰므로 하나라도 실패하면 모두 취소한다
    public ReviewDto create(ReviewCreateCommand command) {
        UserSummary author = userReader.getSummary(command.userId());
        contentRatingUpdater.addRating(command.contentId(), command.rating());
        return reviewService.create(command, author);
    }
}
```

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본은 읽기 전용
public class ReviewService implements ReviewReader, ReviewWriter {

    private final ReviewRepository reviewRepository;
    private final ReviewMapper reviewMapper;
    private final DomainEventPublisher eventPublisher;

    @Transactional // 저장하는 메서드에만 붙인다
    public ReviewDto create(ReviewCreateCommand command, UserSummary author) {
        UUID userId = command.userId();
        UUID contentId = command.contentId();
        if (reviewRepository.existsByUserIdAndContentId(userId, contentId)) {
            throw new MoplException(ReviewErrorCode.REVIEW_ALREADY_EXISTS,
                Map.of("contentId", contentId));
        }
        Review review = reviewRepository.save(
            Review.create(userId, contentId, command.text(), command.rating()));
        eventPublisher.publish(
            ReviewCreatedEvent.of(review.getId(), review.getUserId()));
        return reviewMapper.toDto(review, author);
    }
}
```

마지막 줄의 `reviewMapper`는 Entity를 `ReviewDto`로 바꿉니다. 만드는 방법은 [Mapper](mapper.html)에 있습니다.

## 어디에 쓸까요

| 할 일 | 쓰는 곳 |
| --- | --- |
| 값이 비었는지, 형식이 맞는지 | `Request`의 검증 어노테이션 |
| 내 테이블만 보면 아는 규칙 | Service |
| 다른 도메인을 봐야 아는 것 | Facade |
| 다른 도메인에서 읽기 | Facade에서 그 도메인의 `Reader` |
| 다른 도메인에 함께 쓰기 | Facade에서 그 도메인이 `port/in`에 연 인터페이스 |
| 저장이 끝난 뒤 이어서 할 일 | Service에서 [이벤트 발행](common.html#이벤트로-알리기) |

`ContentRatingUpdater`처럼 다른 도메인에 쓰는 창구는 필요할 때 그 도메인 담당자와 정해 만듭니다. 만드는 방법은 [포트와 어댑터](ports.html)에 있습니다.

## 예외 던지기

도메인마다 있는 `{Domain}ErrorCode`에서 골라 던집니다. 예외 클래스는 새로 만들지 않습니다. `USER_NOT_FOUND`처럼 찾지 못했을 때 쓰는 코드는 이미 있습니다.

```java
throw new MoplException(UserErrorCode.USER_NOT_FOUND, Map.of("userId", userId));
```

그러면 이런 응답이 나갑니다.

{% include shot.html src="img/logic-404.png" size="1480x482" alt="Swagger에서 본 404 응답. exceptionName은 USER_NOT_FOUND, message는 사용자를 찾을 수 없습니다, details에 userId가 들어 있다" caption="없는 사용자를 조회했을 때 Swagger에 보이는 응답" pins="8.4,24;50.9,59.5;57.2,66.8;66.9,78.6" %}

1. `HttpStatus`에 적은 상태 코드입니다.
2. 에러 코드의 이름입니다.
3. 에러 코드에 적은 문장입니다.
4. `Map`으로 넘긴 값입니다. FE까지 그대로 나가니 id 같은 값만 넣습니다.

맞는 코드가 없으면 한 줄을 추가합니다. 위의 리뷰 예시는 이 코드를 새로 넣어야 돕니다. 상태 코드는 [유즈케이스](../usecase/)의 예외 흐름을 따릅니다.

```java
// ReviewErrorCode
REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "리뷰를 찾을 수 없습니다."), // 있던 줄
REVIEW_ALREADY_EXISTS(HttpStatus.BAD_REQUEST, "이미 리뷰를 작성했습니다.");
```

입력값 검증 실패는 400, 예상하지 못한 예외는 500으로 `GlobalExceptionHandler`가 바꿔 줍니다. 로그도 여기서 남기므로 던지기 전에 또 남기지 않습니다.

## 자주 틀리는 것

| 이런 일이 생기면 | 이렇게 고칩니다 |
| --- | --- |
| 다른 도메인을 불렀더니 빌드가 실패한다 | Service나 Repository 대신 그 도메인의 `Reader`를 부릅니다 |
| 이벤트를 보냈는데 아무 일도 없다 | `@Transactional`이 붙은 Service 메서드에서 발행합니다. 밖에서 발행하면 오류 없이 사라집니다 |
| 내가 던진 예외 대신 500이 나간다 | `Map.of`에 `null`이 들어갔는지 봅니다. 값이 있을 때만 넣습니다 |

다음은 [트랜잭션과 동시 요청](tx.html)입니다.
