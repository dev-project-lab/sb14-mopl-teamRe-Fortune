---
title: 테스트
---
# 테스트

Docker를 켜고 `./gradlew test`를 실행합니다. 테스트용 DB와 Redis가 따로 떴다가 사라지므로 개발 DB는 그대로입니다.
{: .lead}

```sh
./gradlew test
```

하나만 실행하려면 이름을 적습니다.

```sh
./gradlew test --tests '*ArchitectureTest'
```

## 지금 있는 테스트

| 테스트 | 무엇을 막나요 |
| --- | --- |
| `ArchitectureTest` | [패키지 구조와 계층 규칙](where.html)을 어긴 코드 |
| `ApiContractTest` | [공식 명세](api.html)와 다른 API |
| `MoplApplicationTests` | 앱이 켜지지 않는 것, [SQL과 Entity](db.html)의 컬럼이나 타입이 다른 것 |
| `EntityColumnTest` | enum 값이 SQL의 CHECK에 없는 것, `@Column`에 적은 길이와 자릿수와 `nullable = false`가 SQL과 다른 것 |
| `ApiContractComparisonTest` | 명세를 비교하는 도구가 고장 난 것 |

`ArchitectureTest`와 `ApiContractComparisonTest`는 Docker 없이도 실행됩니다. 도메인 테스트는 아직 없으니 기능을 만들면서 함께 추가합니다.

## 실패한 이유 찾기

터미널에는 이유가 거의 나오지 않습니다. 리포트를 열어야 합니다.

{% include shot.html src="img/test-terminal.png" size="1280x572" alt="ArchitectureTest의 REPOSITORY_STAYS_IN_ITS_DOMAIN이 실패했고 리포트 주소가 나온다" caption="실제로 실행한 출력입니다." pins="67.5,90.8" %}

1. 이 파일을 브라우저로 엽니다. 위치는 항상 `build/reports/tests/test/index.html`입니다.

{% include shot.html src="img/test-report.png" size="1920x220" alt="테스트 리포트의 Failed 탭에 ArchitectureTest가 빨간 링크로 보인다" caption="브라우저로 연 리포트" pins="2.7,78" %}

1. 빨간 이름을 누르고, 다음 화면에서 실패한 테스트를 한 번 더 누릅니다. `Failure details`에 이유가 나옵니다. 글이 잘려 보이면 화면 아래의 `Wrap lines`를 켭니다.

## 새 테스트 쓰기

DB가 필요하면 `@SpringBootTest`와 `@Import(PostgresTestConfig.class)`를 함께 붙이고 Docker를 켭니다. `@Import`가 없으면 연결할 DB가 없어 테스트가 시작되지 않습니다. 이미 가입한 이메일을 막는지 보는 예시입니다.

```java
@SpringBootTest
@Import(PostgresTestConfig.class) // 테스트용 DB와 Redis에 연결
@Transactional                    // 끝나면 이 테스트가 넣은 데이터만 되돌림
class UserFacadeTest {

    @Autowired
    private UserFacade userFacade;

    @Test
    @DisplayName("이미 가입한 이메일로는 가입할 수 없다")
    void duplicateEmailFails() {
        UserCreateCommand command =
            new UserCreateCommand("회원", "dup@example.com", "password");
        userFacade.create(command);

        assertThatThrownBy(() -> userFacade.create(command))
            .isInstanceOf(MoplException.class)
            .hasMessage("이미 가입한 이메일입니다.");
    }
}
```

- 기능과 버그 수정은 **실패하는 테스트를 먼저** 씁니다.
- 설명은 `@DisplayName`에 한글로, 메서드 이름은 영문으로 씁니다. 한글 메서드 이름은 빌드가 막습니다.
- 내가 만든 데이터만 정리합니다. 테이블 전체 삭제나 Redis `FLUSHALL`은 쓰지 않습니다.
- PR의 "테스트한 내용"에는 규칙, 권한, 예외처럼 리뷰할 때 알아야 할 것만 골라 적습니다.

## PR에서 결과 보기

PR을 올리면 전체, 통과, 실패한 테스트 수가 댓글로 달립니다. 보는 법은 [PR과 머지](pr.html#올린-뒤-볼-곳)에 있습니다.

<details markdown="1">
<summary>IntelliJ에서 바로 실행할 때</summary>

`test` 프로필을 지정합니다. 빼면 `local` 프로필로 실행됩니다. DB가 필요한 테스트에 `@Import(PostgresTestConfig.class)`가 있는지도 확인합니다.
</details>

<details markdown="1">
<summary>자주 만나는 문제</summary>

| 이런 일이 생기면 | 이렇게 |
| --- | --- |
| `Could not find a valid Docker environment` | Docker를 켭니다 |
| 이벤트 리스너가 실행되지 않음 | `@Transactional` 테스트는 저장을 되돌리므로 `AFTER_COMMIT` 리스너가 실행되지 않습니다. 이 테스트에서는 `@Transactional`을 빼고 넣은 데이터를 직접 지웁니다 |

</details>

테스트가 통과하면 [PR을 올립니다](pr.html).
