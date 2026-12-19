#!/usr/bin/env bash
# 기본 실행은 조회만 한다. 기존 브랜치와 라벨은 변경하지 않는다.
set -euo pipefail
repo=dev-project-lab/sb14-mopl-teamRe-Fortune
case "${1:-}" in
  ''|--apply) ;;
  *) echo "Usage: $0 [--apply]" >&2; exit 2 ;;
esac
main=$(gh api "repos/$repo/git/ref/heads/main" --jq .object.sha)
branches=$(gh api --paginate "repos/$repo/branches?per_page=100" --jq '.[].name')
labels=$(gh api --paginate "repos/$repo/labels?per_page=100" --jq '.[].name')
echo "$repo (main $main)"
if ! grep -Fxq develop <<< "$branches"; then
  echo "+ develop from main"
  if [[ ${1:-} == --apply ]]; then
    gh api --method POST "repos/$repo/git/refs" -f ref=refs/heads/develop -f sha="$main" --silent
  fi
fi
for item in feat:0E8A16 fix:D73A4A refactor:5319E7 test:FBCA04 docs:0075CA chore:CFD3D7; do
  name=${item%:*}
  if ! grep -Fxq "$name" <<< "$labels"; then
    echo "+ label $name"
    if [[ ${1:-} == --apply ]]; then
      gh label create "$name" --repo "$repo" --color "${item#*:}"
    fi
  fi
done
