#!/bin/sh
# 새 SQL과 ADR을 최신 develop과 비교한다. 파일과 커밋은 바꾸지 않고, ❌가 하나라도 있으면 1로 끝난다.
# 빌드는 빈 DB에 SQL을 처음부터 실행하므로 순서가 틀려도 통과한다. 그래서 build.yml도 이 파일을 실행한다.
cd "$(git rev-parse --show-toplevel)" || exit 1
base=origin/develop
sql=src/main/resources/db/migration
now=$(TZ=KST-9 date +V%Y%m%d_%H%M) # 지역 이름(Asia/Seoul)은 Windows Git Bash에 없을 수 있다
fail=0
g() { git -c core.quotepath=false "$@"; }
bad() {
  [ -n "$2" ] || return 0
  fail=1
  echo "❌ $1"
  printf '%s\n' "$2" | sed 's/^/     /'
  [ -z "$GITHUB_ACTIONS" ] || echo "::error::$1 $(echo "$2" | tr '\n' ' ')"
}
added() { g diff --diff-filter=A --name-only --merge-base $base -- "$1"; g ls-files -o --exclude-standard -- "$1"; } # 커밋하지 않은 새 파일도 본다

# CI는 checkout할 때 이미 받아 왔다
[ -n "$GITHUB_ACTIONS" ] || git fetch -q origin || { echo "❌ origin을 받아 오지 못했습니다. 네트워크와 GitHub 로그인을 확인하세요."; exit 1; }
git merge-base $base HEAD > /dev/null 2>&1 || { echo "❌ ${base}와 비교할 수 없습니다. git fetch origin develop:refs/remotes/origin/develop 을 실행하세요."; exit 1; }

# SQL
bad "develop에 있는 SQL을 고치거나 지웠습니다. 되돌리고 새 SQL 파일을 만드세요." \
  "$(g diff --no-renames --diff-filter=a --name-only --merge-base $base -- "$sql/*.sql")"
last=$(g ls-tree -r --name-only $base $sql/ | sed 's|.*/||' | grep '\.sql$' | LC_ALL=C sort | tail -n 1)
new=$(added "$sql/*.sql" | sed 's|.*/||')
bad "SQL 이름은 V연월일_시분__영문_설명.sql 이어야 합니다." "$(echo "$new" | grep -Ev '^(V[0-9]{8}_[0-9]{4}__[a-z0-9_]+\.sql)?$')"
bad "SQL의 시각이 미래입니다. 지금 시각($now)으로 바꾸세요." \
  "$(echo "$new" | awk -v now="$now" '/^V[0-9]+_[0-9]+__/ && substr($0, 1, 14) > now')"
bad "develop의 마지막 SQL($last)보다 뒤여야 합니다. 지금 시각($now)으로 바꾸세요." \
  "$(echo "$new" | awk -v last="$last" '/^V[0-9]+_[0-9]+__/ && substr($0, 1, 14) <= substr(last, 1, 14)')"

# 빌드는 빈 DB를 쓰므로 행이 있을 때만 실패하는 SQL을 잡지 못한다. 가장 흔한 실수 하나만 막고 나머지는 리뷰에서 본다
bad "이미 있는 테이블에 기본값 없는 NOT NULL 컬럼을 더하면 데이터가 있는 DB에서 앱이 켜지지 않습니다. DEFAULT를 적거나, NULL을 허용해 더하고 UPDATE로 채운 뒤 SET NOT NULL을 실행하세요." \
  "$(added "$sql/*.sql" | LC_ALL=C sort | while read -r file; do
    echo "file ${file##*/};"
    sed "s/'[^']*'//g; s/--.*//" "$file"
    echo ";"
  done | tr '\r\n\t' '   ' | tr ';' '\n' | awk '
    { line = tolower($0); gsub(/ +/, " ", line); sub(/^ /, "", line); split(line, word, " ") }
    line ~ /^file / { file = $2 }
    line ~ /^create table / { created[word[3]] = 1 }
    line ~ /^alter table / && !(word[3] in created) {
      sub(/^alter table [^ ]+ /, "", line)
      gsub(/, ?(add|alter|drop) /, "\n&", line)
      count = split(line, parts, "\n")
      for (i = 1; i <= count; i++) {
        part = parts[i] " "; sub(/^[ ,]+/, "", part)
        if (part !~ /^add / || part ~ /^add (constraint|check|unique|primary|foreign) /) continue
        sub(/^add (column )?/, "", part)
        column = part; sub(/ .*/, "", column); sub(/^[^ ]+/, "", part) # default_locale 같은 이름이 있어 이름은 빼고 본다
        if (part ~ / not null / && part !~ / (default|generated) /) print file ": " word[3] "." column
      }
    }')"

# ADR
bad "develop에 이미 있는 ADR 번호입니다. 다음 번호로 바꾸세요." \
  "$(added docs/adr | sed -nE 's|.*/(adr-[a-z]+-[0-9]+)-.*\.md$|\1|p' | while read -r id; do g ls-tree --name-only $base docs/adr/ | grep "/$id-"; done)"

[ "$fail" -ne 0 ] || echo "✅ SQL과 ADR 번호에 문제가 없습니다."
exit "$fail"
