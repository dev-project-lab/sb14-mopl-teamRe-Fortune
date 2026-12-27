---
name: migrate
description: 바뀐 Entity에 맞춰 Flyway 마이그레이션 SQL을 만들고 검증합니다. Entity의 필드나 테이블, 제약을 바꿨을 때 사용합니다.
---

# 마이그레이션 SQL 만들기

SQL만 만들고 고친다. Java 코드가 틀렸으면 고칠 곳을 알려 주고 작성자에게 맡긴다.

## 1. 차이 찾기

`git fetch origin` 뒤에 `git diff --merge-base origin/develop`과 `git status --short -uall`로 바뀐 코드를 모두 찾는다. 새 파일은 diff에 나오지 않으므로 따로 읽는다. Entity와 함께 `BaseEntity`, Entity가 쓰는 enum, `@Embeddable`, 변환기도 본다.

`src/main/resources/db/migration/`의 SQL을 순서대로 읽고, 바뀐 필드마다 컬럼, 타입, 길이, NOT NULL, UNIQUE, CHECK(enum 값 포함), FK, 삭제 규칙, 인덱스를 대조한다.

- **SQL에 없으면** SQL을 만든다.
- **SQL과 다르면** 바꾸기로 한 근거가 이슈나 대화에 있을 때만 SQL을 만든다. 없으면 어느 쪽이 맞는지 묻는다. 테이블이 먼저 만들어져 있어 Entity가 틀렸을 수 있다. Entity에 길이나 NOT NULL을 적지 않은 것은 다른 것으로 보지 않는다.
- **develop에 있는 SQL 파일이 고쳐져 있으면** 되돌리고 새 SQL로 옮겨도 되는지 묻는다.

만들 SQL이 없으면 3단계의 검증만 하고 결과를 알린 뒤 끝낸다.

## 2. SQL 쓰기

- **파일**: develop에 있는 SQL은 그대로 두고 새 파일을 만든다. 이 브랜치에서 만든 SQL이 있으면 그 파일을 고친다. 그 SQL을 로컬 DB에서 이미 실행했다면 `docs/guide/db.md`의 "로컬 DB 삭제"가 필요하다고 알린다.
- **이름**: `TZ=KST-9 date +V%Y%m%d_%H%M`의 결과 뒤에 `__영문_설명.sql`을 붙인다.
- **제약 이름과 `COMMENT`**: `V20261223_0900__init.sql` 맨 위 주석을 따른다. 설명할 근거가 없으면 이름만 적는다.
- **기존 행**: NOT NULL 컬럼 추가, UNIQUE나 CHECK 추가, 길이 줄이기는 기존 행 때문에 실패할 수 있다. 검증은 빈 DB에서 하므로 `pr-check.sh`가 막는 기본값 없는 NOT NULL 컬럼 말고는 잡지 못한다. 기존 행을 어떻게 할지 작성자에게 묻는다.
- **사라지는 데이터**: 컬럼이나 테이블을 지우거나 타입을 바꾸기 전에 무엇이 사라지는지 알리고 확인받는다. 이름을 바꾼 것으로 보이면 맞는지 묻고 `RENAME`을 쓴다.

## 3. 검증하기

Docker가 필요하다. 임시 DB를 쓰므로 개발 DB에는 영향이 없다.

1. `./gradlew test --tests '*MoplApplicationTests' --tests '*EntityColumnTest'`: 테이블, 컬럼, 타입, enum의 CHECK, Entity에 적은 NOT NULL과 길이와 자릿수
2. `node scripts/erd/build.mjs`: 빠진 `COMMENT`
3. `sh scripts/pr-check.sh`: 파일 이름, 시각 순서, develop에 있는 SQL을 고쳤는지, 이미 있는 테이블에 기본값 없는 NOT NULL 컬럼을 더했는지

UNIQUE, FK와 삭제 규칙, 범위를 정한 CHECK, 인덱스는 잡지 못하므로 SQL과 한 줄씩 대조한다. SQL이 틀렸으면 고쳐서 다시 검증하고, Entity가 틀렸으면 고칠 줄을 알리고 멈춘다.

## 4. 확인받고 커밋하기

SQL 파일의 경로, 바뀌는 테이블과 컬럼, 기존 데이터에 생기는 일, 검증 결과 줄, 직접 대조한 항목, 커밋 이름을 답변에 적는다. 전문은 보여 달라고 할 때 적는다. 승인하면 그 파일만 커밋하고 push는 하지 않는다.
