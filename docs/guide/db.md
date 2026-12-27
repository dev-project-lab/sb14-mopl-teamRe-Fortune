---
title: DB 바꾸기
---
# DB 바꾸기

테이블은 SQL 파일로 바꿉니다. 새 SQL 파일을 추가하고, Entity도 같은 PR에서 고칩니다.
{: .lead}

## 먼저, SQL이 필요한가요?

테이블 15개는 이미 SQL로 만들어져 있고, Entity는 아직 필드가 비어 있습니다. 그래서 처음에는 Entity만 채우면 되는 일이 많습니다. [ERD](../erd/)에서 먼저 찾아봅니다. 단, `auth_sessions`와 `history_sessions`는 Entity 파일도 없어 새로 만들어야 합니다.

| 상황 | 할 일 |
| --- | --- |
| ERD에 있는 컬럼을 Entity에 적는다 | Entity만 고칩니다 |
| ERD에 없는 컬럼이나 테이블이 필요하다 | SQL을 추가하고 Entity를 고칩니다 |
| 있는 컬럼의 길이나 제약을 바꾼다 | SQL을 추가하고 Entity를 고칩니다 |

ID와 만든 시각, 고친 시각은 Entity에 적지 않습니다. `BaseEntity`를 상속하면 저장할 때 자동으로 채워집니다.

## 컬럼 하나 추가하기

**1. SQL 파일을 만듭니다.** `src/main/resources/db/migration` 폴더에 둡니다. 이름은 `V날짜_시각__설명.sql`이고, 설명 앞의 밑줄은 **두 개**입니다.

```sql
-- V20261226_1400__add_nickname.sql
ALTER TABLE users ADD COLUMN nickname VARCHAR(50);
COMMENT ON COLUMN users.nickname IS '별명';
```

테이블과 컬럼마다 한글 `COMMENT`를 적습니다. ERD에 그대로 보입니다.

**2. Entity에 같은 필드를 넣습니다.**

```java
@Column(length = 50)
private String nickname;
```

**3. SQL과 Entity가 맞는지 확인합니다.** Docker만 켜 두면 됩니다. 개발 DB는 건드리지 않습니다.

```sh
./gradlew test --tests '*MoplApplicationTests' --tests '*EntityColumnTest'
```

**4. ERD를 만들어 눈으로 봅니다.** 끝나면 `build/erd/index.html`을 엽니다.

```sh
node scripts/erd/build.mjs
```

{% include shot.html src="img/db-erd.png" size="1952x934" alt="ERD에서 users 테이블을 누르면 오른쪽에 컬럼 목록이 나오고, 그 끝에 nickname 별명 varchar(50)이 있다" caption="위의 SQL을 넣고 만든 ERD" pins="26.3,11.6;60.2,78.5" %}

1. 바꾼 테이블을 누릅니다.
2. 오른쪽 목록을 내려 추가한 컬럼과 `COMMENT`가 보이면 됩니다.

PR을 올리면 `docs` 검사 화면의 `erd-preview.html`로도 볼 수 있고, 머지하면 [ERD](../erd/) 탭에 반영됩니다.

## 앱이 안 켜진다면

SQL과 Entity가 다르면 앱이 켜지지 않고 테스트도 실패합니다. SQL 없이 Entity에만 `nickname`을 넣었을 때입니다.

{% include shot.html src="img/db-mismatch.png" size="1280x436" alt="Application run failed. Schema validation: missing column [nickname] in table [users]" caption="실제로 실행한 출력입니다. 맨 아래쪽 Caused by에 이유가 나옵니다." pins="86,87.8" %}

1. `users` 테이블에 `nickname` 컬럼이 없다는 뜻입니다.

| 이 메시지가 보이면 | 이유와 고치는 법 |
| --- | --- |
| `missing column [nickname] in table [users]` | SQL이 없습니다. 파일을 추가합니다 |
| `Invalid SQL filenames found` | 파일 이름이 틀렸습니다. 설명 앞의 밑줄이 두 개인지 봅니다 |
| `users.name 길이: Entity 50, SQL 100` | `@Column`에 적은 값이 SQL과 다릅니다. Entity가 맞으면 SQL을 추가하고, 아니면 SQL과 같게 적습니다 |
| `users.role CHECK에 없는 enum 값: GUEST` | enum에 값을 더했다면 CHECK를 바꾸는 SQL도 추가합니다 |
| `wrong column type encountered in column [rating]` | 타입이 다릅니다. `NUMERIC` 컬럼은 `BigDecimal`로 받습니다 |
| `Migration checksum mismatch` | 이미 실행한 SQL을 고쳤습니다. 되돌리고 새 파일을 추가합니다 |
| `기본값 없는 NOT NULL 컬럼을 더하면` | `DEFAULT`를 적습니다. 기본값을 정할 수 없으면 NULL을 허용해 더하고, `UPDATE`로 채운 뒤 `ALTER COLUMN … SET NOT NULL`을 실행합니다 |
| `COMMENT가 없습니다: users.nickname` | SQL에 `COMMENT`를 적습니다 |

## SQL 순서가 틀렸다면

SQL은 이름에 적힌 시각 순서로 실행됩니다. 내가 PR을 올려 둔 사이에 더 늦은 시각의 SQL이 먼저 머지되면 `build` 검사가 `develop의 마지막 SQL(파일 이름)보다 뒤여야 합니다`라며 실패합니다. 최신 `develop`을 받고 파일 이름의 시각을 지금으로 바꿉니다.

```sh
git fetch origin
git rebase origin/develop
git mv src/main/resources/db/migration/V20261226_1400__add_nickname.sql src/main/resources/db/migration/V20261227_1030__add_nickname.sql
git commit -m "chore: SQL 시각 변경"
git push --force-with-lease
```

내 컴퓨터에서 이미 실행한 SQL이면 이름을 바꾼 뒤 앱이 켜지지 않습니다. 아래의 "아직 머지하지 않은 내 SQL을 고쳤더니"대로 로컬 DB를 비웁니다.

## 꼭 지킬 것

- **develop에 머지된 SQL은 고치거나 지우지 않습니다.** 이미 실행한 DB에서 앱이 켜지지 않습니다. PR에서도 `build` 검사가 막습니다.
- **SQL의 시각은 `develop`에 있는 마지막 SQL보다 늦어야 합니다.** 운영 DB는 이미 실행한 것보다 앞선 SQL이 끼어들면 멈춥니다. 다른 PR이 먼저 머지되면 GitHub가 [브랜치를 최신으로 맞추게](pr.html#브랜치-최신으로-맞추기) 하고 순서를 다시 검사합니다.
- **UNIQUE, FK, 인덱스, 범위를 정한 CHECK는 직접 비교합니다.** SQL과 Entity가 달라도 빌드가 잡지 못합니다.
- **데이터가 있어도 실행되는 SQL인지 봅니다.** 빌드는 빈 DB를 씁니다. SQL 검사는 `ADD COLUMN`에 기본값 없이 NOT NULL을 적은 흔한 모양만 막습니다. UNIQUE나 CHECK를 더하거나, 길이를 줄이거나, 값을 채우지 않고 `SET NOT NULL`을 하는 SQL은 통과하니 직접 봅니다.

<details markdown="1">
<summary>Claude Code를 쓴다면: /migrate</summary>

Entity를 고친 뒤 `/migrate`를 실행합니다. 바뀐 필드를 찾아 SQL이 필요한지 봅니다. 필요하면 SQL을 쓰고 위의 3번과 4번 확인까지 한 다음 보여 줍니다. 승인하면 커밋합니다. 이미 맞으면 알리고 끝납니다.

데이터가 사라질 수 있는 변경은 SQL을 쓰기 전에 먼저 묻습니다. 준비할 것은 [Claude 스킬](skills.html)에 있습니다.
</details>

<details markdown="1">
<summary>아직 머지하지 않은 내 SQL을 고쳤더니 앱이 안 켜져요</summary>

내 로컬 DB가 고치기 전의 SQL을 이미 실행했기 때문입니다. 로컬 DB를 비우고 다시 켭니다. **로컬 DB의 데이터가 모두 지워집니다.**

```sh
docker compose down
docker volume rm mopl_pgdata
```
{: data-name="로컬 DB 삭제" data-st="block"}

</details>

<details markdown="1">
<summary>제약 이름 짓기</summary>

`pk_`, `fk_`, `uq_`, `ck_` 뒤에 테이블과 컬럼을 붙입니다. 다른 테이블을 가리키는 컬럼은 `_id`를 뺍니다. 예: `fk_reviews_user`, `uq_reviews_user_content`

나머지 규칙은 `V20261223_0900__init.sql` 맨 위 주석에 있습니다.
</details>

SQL로 관리하는 이유는 [ADR](../adr/)의 `adr-common-01`에 있습니다. 다음은 [테스트](test.html)입니다.
