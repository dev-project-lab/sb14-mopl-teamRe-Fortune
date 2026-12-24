#!/bin/sh
# 아직 push하지 않은 커밋의 첫 줄에 ADR 번호를 넣는다. 코드, 본문, 작성자, 작성 날짜와 작업 중인 파일은 그대로 둔다.
# 사용법: sh scripts/adr-tag.sh adr-review-01 커밋 [커밋...]
set -eu
export LC_ALL=C # 이모지를 바이트로 다뤄 운영체제마다 같게 동작한다
prefix='^([^a-zA-Z0-9]*(feat|fix|refactor|test|docs|chore))(\([a-z0-9-]+\))?: '
die() { printf '❌ %s\n' "$1" >&2; exit 1; }
info() { git log -1 --format="$1" --date=raw "$2"; }

id=${1:-}
printf '%s\n' "$id" | grep -Eq '^adr-[a-z]+-[0-9]{2,}$' || die "사용법: sh scripts/adr-tag.sh adr-도메인-번호 커밋 [커밋...]"
shift
ref=$(git symbolic-ref -q HEAD) || die "브랜치에서 실행하세요. rebase 중이면 먼저 끝냅니다."
old=$(git rev-parse HEAD)
mine=$(git rev-list --reverse --topo-order HEAD --not --remotes) # push하지 않은 커밋. 오래된 것부터

targets=' '
for name in "$@"; do
  sha=$(git rev-parse -q --verify "$name^{commit}") || die "없는 커밋입니다: $name"
  case "$mine" in *"$sha"*) ;; *) die "이미 push했거나 이 브랜치에 없는 커밋입니다: $name" ;; esac
  info %s "$sha" | grep -Eq "$prefix" || die "첫 줄이 '타입: 설명' 형식이 아닙니다: $(info %s "$sha")"
  info %s "$sha" | grep -Eq "^[^a-zA-Z0-9]*[a-z]+\($id\): " || targets="$targets$sha "
done
[ "$targets" != ' ' ] || { echo "바꿀 커밋이 없습니다."; exit 0; }

# 대상과 그 뒤의 커밋을 같은 내용으로 다시 만든다. 파일을 꺼내지 않으므로 훅이 돌지 않고 충돌도 나지 않는다.
map=''
for sha in $mine; do
  edit='' parents='' moved=''
  for parent in $(info %P "$sha"); do
    new=$(printf '%s\n' "$map" | sed -n "s/^$parent //p")
    parents="$parents -p ${new:-$parent}" moved="$moved$new"
  done
  case "$targets" in *" $sha "*) edit="1s/$prefix/\\1($id): /" ;; *) [ -n "$moved" ] || continue ;; esac
  if git cat-file commit "$sha" | sed '/^$/q' | grep -q '^gpgsig'; then
    die "서명한 커밋을 다시 만들면 서명이 사라져 멈춥니다. 바뀐 커밋은 없습니다: $(info '%h %s' "$sha")"
  fi
  # shellcheck disable=SC2086 # 부모가 둘일 수 있어 나눠 넘긴다
  new=$(git cat-file commit "$sha" | sed '1,/^$/d' | sed -E "$edit" |
    GIT_AUTHOR_NAME=$(info %an "$sha") GIT_AUTHOR_EMAIL=$(info %ae "$sha") GIT_AUTHOR_DATE=$(info %ad "$sha") \
    git commit-tree "$sha^{tree}" $parents)
  map="$map
$sha $new"
  [ -z "$edit" ] || printf '%s → %s\n' "$(info %s "$sha")" "$(info %s "$new")"
done
git update-ref -m "adr-tag: $id" "$ref" "$new" "$old"
echo "되돌리기: git reset --soft $(git rev-parse --short "$old")"
