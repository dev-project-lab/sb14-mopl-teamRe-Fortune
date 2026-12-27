---
title: 패키지 구조와 계층 규칙
---
# 패키지 구조와 계층 규칙

요청을 받는 코드는 `adapter`, 처리하는 코드는 `application`, Entity와 에러 코드는 `domain`에 둡니다. 요청은 Controller, Facade, Service, Repository 순서로만 지나갑니다.
{: .lead}

<style>
.wf { display: grid; grid-template-columns: minmax(0, 1.15fr) 34px minmax(0, 1fr); padding: 16px; border-radius: 12px; background: var(--bg); font-size: 14px; line-height: 1.5; }
.wf div { grid-column: 1; padding: 11px 14px; border: 1px solid var(--line-2); border-radius: 10px; background: var(--surface); } .wf .side { grid-column: 3; } .wf .other { border-style: dashed; }
.wf b { display: flex; align-items: center; gap: 8px; font: 700 15px/1.6 var(--mono); } .wf small { display: block; font: 500 12px/1.5 var(--mono); color: var(--ink-3); } .wf div > span { color: var(--ink-2); }
.wf i { display: grid; place-items: center; } .wf i::before { content: ""; width: 7px; height: 7px; border: solid var(--ink-3); border-width: 2px 2px 0 0; transform: rotate(45deg); } .wf .down { grid-column: 1; height: 28px; } .wf .down::before { transform: translateY(-2px) rotate(135deg); }
@media (max-width: 640px) { .wf { grid-template-columns: minmax(0, 1fr); padding: 12px; } .wf .right { display: none; } .wf .side { grid-column: 1; margin: 6px 0 0 22px; } }
</style>
<figure class="shot">
<div class="wf" role="img" aria-label="ReviewController가 ReviewFacade를, ReviewFacade가 ReviewService를, ReviewService가 ReviewRepository를 부릅니다. ReviewFacade는 다른 도메인의 UserReader를, ReviewService는 자기 도메인의 Review를 씁니다.">
<div><small>adapter/in/web</small><b><span class="z-no">1</span>ReviewController</b><span>요청을 받아 넘깁니다</span></div>
<i class="down"></i>
<div><small>application/service</small><b><span class="z-no">2</span>ReviewFacade</b><span>필요한 도메인을 불러 조합합니다</span></div><i class="right"></i><div class="side other"><small>user/application/port/in</small><b>UserReader</b><span>다른 도메인이 열어 둔 창구</span></div>
<i class="down"></i>
<div><small>application/service</small><b><span class="z-no">3</span>ReviewService</b><span>내 규칙을 확인하고 저장합니다</span></div><i class="right"></i><div class="side"><small>domain</small><b>Review, ReviewErrorCode</b><span>Entity와 에러 코드</span></div>
<i class="down"></i>
<div><small>adapter/out/persistence</small><b><span class="z-no">4</span>ReviewRepository</b><span>DB에서 읽고 씁니다</span></div>
</div>
<figcaption>그림: 리뷰 요청이 지나가는 길. 할 일이 한 줄뿐이어도 Facade를 거칩니다.</figcaption>
</figure>

## 폴더에서 찾기

파일은 대부분 빈 틀로 이미 있습니다. 새로 만들기 전에 내 도메인 폴더를 먼저 보고 내용을 채웁니다.

```text
com/sprint/mopl/review
  adapter
    in/web           ReviewApi, ReviewController
    in/web/dto       ReviewCreateRequest, ReviewUpdateRequest,
                     ReviewSearchRequest
    in/event         ReviewEventListener
    out/persistence  ReviewRepository, ReviewQueryRepository(Impl)
  application
    dto              ReviewCreateCommand, ReviewUpdateCommand,
                     ReviewSearchQuery, ReviewDto
    mapper           ReviewMapper
    port/in          ReviewReader, ReviewWriter
    service          ReviewFacade, ReviewService
  domain             Review, ReviewErrorCode, ReviewCreatedEvent
```
{: data-name="폴더 구조"}

기능을 다 만든 뒤에도 쓰지 않는 파일은 지웁니다.

## 저장하는 메서드에는 @Transactional

Service 클래스에는 `@Transactional(readOnly = true)`를 붙이고, 저장, 수정, 삭제하는 메서드에는 `@Transactional`을 따로 붙입니다.

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    @Transactional // 빠지면 저장되지 않는다
    public ReviewDto create(ReviewCreateCommand command) { ... }
}
```

메서드에 빠뜨린 것은 빌드가 잡지 못하므로 직접 확인합니다. 자세한 내용은 [트랜잭션과 동시 요청](tx.html)에 있습니다.

## 규칙을 어기면

`ArchitectureTest`가 막아서 빌드가 실패합니다. 아래는 `ReviewFacade`가 `UserRepository`를 직접 불렀을 때의 테스트 리포트입니다.

{% include shot.html src="img/where-fail.png" size="1492x706" alt="ArchitectureTest 실패 이유. 다른 도메인의 테이블은 그 도메인의 port/in으로만 읽고 쓴다는 규칙과 ReviewFacade.java 24번째 줄이 보인다" caption="build/reports/tests/test/index.html에서 실패한 테스트를 누른 화면. 글자를 가리는 Copy 단추는 뺐습니다." pins="9.6,34.7;32.0,92.5" %}

1. **어긴 규칙**입니다. `because` 뒤에 이유가 한글로 나옵니다.
2. **고칠 파일과 줄**입니다. 여기서는 `UserRepository` 대신 `UserReader`를 부르면 통과합니다.

리포트를 여는 방법은 [테스트](test.html#실패한-이유-찾기)에 있습니다.

<details markdown="1">
<summary>빌드가 막는 규칙 10가지</summary>

| 하면 안 되는 것 | 이렇게 |
| --- | --- |
| Controller가 Service를 부름 | 자기 Facade를 부릅니다. `SseController`만 예외입니다 |
| Facade가 다른 Facade를 부름 | 그 도메인의 `port/in` 인터페이스를 부릅니다 |
| Service가 다른 Service를 부름 | 둘을 부르는 일은 Facade가 맡습니다 |
| 다른 도메인의 Service를 씀 | `port/in` 인터페이스를 부릅니다 |
| 다른 도메인의 Repository를 씀 | `port/in` 인터페이스를 부릅니다 |
| 도메인끼리 서로 물고 돔 | 되돌아가는 호출을 이벤트로 바꿉니다 |
| `common`이 도메인을 import함 | `common`에 인터페이스를 두고 도메인이 구현합니다 |
| Service가 Entity를 밖으로 돌려줌 | [Mapper](mapper.html)로 `ReviewDto` 같은 record로 바꿔 돌려줍니다 |
| 이벤트에 Entity를 담음 | id처럼 필요한 값만 담습니다 |
| Repository를 쓰는 Service에 읽기 전용 표시가 없음 | 클래스에 `@Transactional(readOnly = true)`를 붙입니다 |

`application`에서 `Request`를 import하는 것과 Facade가 자기 Repository를 부르는 것은 빌드가 잡지 못합니다. 리뷰에서 확인합니다.
</details>

<details markdown="1">
<summary>폴더가 따로 없는 테이블은 어디에 두나요?</summary>

따로 요청을 받지 않는 테이블은 부모 도메인에 둡니다.

| 부모 도메인 | 함께 두는 Entity |
| --- | --- |
| `content` | `ContentTag` |
| `playlist` | `PlaylistContent`, `Subscription` |
| `conversation` | `UserConversation`, `DirectMessage` |

`auth`에는 아직 Entity가 없습니다. `auth_sessions`와 `history_sessions`의 Entity는 `auth/domain`에 새로 만듭니다.

</details>

<details markdown="1">
<summary>도메인이 아닌 폴더</summary>

- `common`: 모든 도메인이 함께 쓰는 설정, 응답, 예외, 이벤트입니다.
- `sse`: 알림과 DM이 함께 쓰는 전송 수단입니다. Entity와 Facade가 없고 `SseController`가 `SseService`를 바로 부릅니다.
</details>

## 만들다가 막히면

| 하려는 일 | 볼 글 |
| --- | --- |
| 내 도메인이 맡은 일 보기 | [도메인 한눈에 보기](domains.html) |
| 다른 도메인이나 바깥 서비스 부르기 | [포트와 어댑터](ports.html) |
| 이미 있는 공통 코드와 이벤트 쓰기 | [공통 코드와 이벤트](common.html) |

다음은 [이름 짓기](names.html)입니다. 전체 설명은 [아키텍처 문서](../architecture.html)에 있습니다.
