-- 리뷰를 동시에 수정할 때 나중 요청이 먼저 저장한 내용을 덮어쓰지 않게 한다. (adr-review-01)
-- 이미 있는 리뷰는 새 리뷰의 첫 값과 같은 0으로 채운다.
ALTER TABLE reviews ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN reviews.version IS '버전: 수정할 때마다 1씩 늘어난다. 동시에 수정했는지 확인하는 값';
