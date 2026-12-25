---
title: DB 스키마 변경
---
# DB 스키마 변경

테이블은 새 SQL 파일로만 바꿉니다. 이미 머지된 SQL은 고치지 않습니다.
{: .lead}

## SQL이 필요한지 먼저 보기

테이블 15개는 이미 있습니다. [ERD](../erd/)에 있는 컬럼이면 SQL 없이 [Entity만 채웁니다](entity.html).

ERD에 없는 것이 필요할 때만 `src/main/resources/db/migration`에 SQL을 추가하고, Entity도 같은 PR에서 고칩니다. 쓰는 순서는 [DB 바꾸기](db.html)에 있습니다.

## 빌드가 막는 것

| 막히는 것 | 이렇게 |
| --- | --- |
| 머지된 SQL을 고치거나 지움 | 되돌리고 새 SQL 파일을 추가합니다 |
| 틀린 파일 이름 | `V20261226_1400__add_nickname.sql`처럼 짓습니다. 설명 앞의 밑줄은 두 개입니다 |
| `develop`의 마지막 SQL보다 이르거나 미래인 시각 | 파일 이름의 시각을 지금으로 바꿉니다 |
| SQL과 Entity가 다름 | 컬럼, 타입, `@Column`에 적은 길이와 `nullable = false`, enum 값을 맞춥니다 |
| 이미 있는 테이블에 기본값 없는 NOT NULL 컬럼을 더함 | `DEFAULT`를 적습니다 |

오류 메시지로 고치는 법을 찾으려면 [DB 바꾸기](db.html#앱이-안-켜진다면)를 봅니다.

## COMMENT도 적기

새 테이블과 컬럼에는 한글 `COMMENT`를 적습니다. 빠지면 `docs` 검사가 실패합니다. 머지는 되지만 그 뒤로 이 사이트가 배포되지 않습니다.

```sql
COMMENT ON COLUMN users.nickname IS '별명';
```

## 만들다가 막히면

| 하려는 일 | 볼 글 |
| --- | --- |
| 필드 채우기, 값 고치기 | [Entity 만들기](entity.html) |
| 조회 쿼리, 커서 목록 | [Repository와 QueryDSL](repository.html) |
| 저장이 안 되거나 동시에 요청이 올 때 | [트랜잭션과 동시 요청](tx.html) |
| SQL 쓰는 순서와 확인하는 법 | [DB 바꾸기](db.html) |

다음은 [ADR 남기기](rule-adr.html)입니다.
