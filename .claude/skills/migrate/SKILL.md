---
name: migrate
description: 바뀐 Entity에 맞춰 Flyway 마이그레이션 SQL을 만들고 검증합니다. Entity의 필드나 테이블, 제약을 바꿨을 때 사용합니다.
---

# 마이그레이션 SQL 만들기

## 1. 차이 찾기

`git fetch origin` 뒤에 `git diff --merge-base origin/develop`에서 Entity 변경을 모두 찾고, `src/main/resources/db/migration/`의 SQL을 순서대로 읽어 지금 테이블 구조와 대조한다. 컬럼, 타입, 길이, NOT NULL, UNIQUE, CHECK, FK, 삭제 규칙, 인덱스를 본다.

바뀐 Entity 필드마다 "SQL 필요" 또는 "이미 있음"이 정해지면 다음으로 간다. 필요한 SQL이 없으면 없다고 알리고 멈춘다.

## 2. SQL 쓰기

- **파일**: develop에 있는 SQL은 이미 실행된 기록이므로 그대로 두고 새 파일을 만든다. 이 브랜치에서 만든 SQL이 있으면 새로 만들지 않고 그 파일을 고친다.
- **이름**: `V연월일_시분__영문_설명.sql`. 지금 시각을 쓰고, develop의 마지막 버전보다 뒤인지 확인한다.
- **제약 이름과 공통 규칙**: `V20261223_0900__init.sql` 맨 위 주석을 따른다.
- **설명**: 새 테이블과 컬럼에 `COMMENT`를 `이름: 설명` 형식의 한글로 적는다.
- **이미 있는 테이블에 NOT NULL 컬럼을 더할 때**: 기존 행에 넣을 값을 정해야 한다. 값을 작성자에게 묻는다.

데이터가 사라지거나 바뀌는 변경(컬럼과 테이블 삭제, 이름 변경, 타입 변경, 길이 줄이기)은 쓰기 전에 무엇이 사라지는지 알리고 작성자의 확인을 받는다. 이름만 바꾼 것이면 `RENAME`을 쓴다.

## 3. 검증하기

Docker를 켜고 두 가지를 실행한다. 둘 다 임시 DB를 쓰므로 개발 DB에는 영향이 없다.

1. `./gradlew test --tests '*MoplApplicationTests'`: SQL을 모두 적용하고 Entity와 맞는지 본다.
2. `node scripts/erd/build.mjs`: `COMMENT`가 빠졌는지 보고 ERD를 만든다.

첫 번째 검사는 테이블과 컬럼이 있는지, 타입이 맞는지만 본다. NOT NULL, 길이, UNIQUE, CHECK, FK는 1단계의 목록과 SQL을 한 줄씩 대조해 확인한다.

## 4. 확인받고 커밋하기

SQL과 검증 결과를 보여 주고, 승인하면 Entity 변경과 같은 PR에 들어가도록 커밋한다.
