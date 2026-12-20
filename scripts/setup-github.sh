#!/usr/bin/env bash
# 기본 실행은 조회만 한다. --apply 옵션 시 없는 브랜치, 라벨, Ruleset을 생성한다.
set -euo pipefail
repo=dev-project-lab/sb14-mopl-teamRe-Fortune
case "${1:-}" in
  ''|--apply) ;;
  *) echo "Usage: $0 [--apply]" >&2; exit 2 ;;
esac
apply=false
[[ ${1:-} == --apply ]] && apply=true

main=$(gh api "repos/$repo/git/ref/heads/main" --jq .object.sha)
branches=$(gh api --paginate "repos/$repo/branches?per_page=100" --jq '.[].name')
labels=$(gh api --paginate "repos/$repo/labels?per_page=100" --jq '.[].name')
rulesets=$(gh api --paginate "repos/$repo/rulesets?per_page=100" --jq '.[].name')

echo "$repo (main $main)"

if ! grep -Fxq develop <<< "$branches"; then
  echo "+ develop from main"
  if $apply; then
    gh api --method POST "repos/$repo/git/refs" -f ref=refs/heads/develop -f sha="$main" --silent
  fi
fi

for item in feat:0E8A16 fix:D73A4A refactor:5319E7 test:FBCA04 docs:0075CA chore:CFD3D7; do
  name=${item%:*}
  if ! grep -Fxq "$name" <<< "$labels"; then
    echo "+ label $name"
    if $apply; then
      gh label create "$name" --repo "$repo" --color "${item#*:}"
    fi
  fi
done

ensure_ruleset() {
  local name="$1"
  local payload="$2"
  if grep -Fxq "$name" <<< "$rulesets"; then
    echo "= ruleset $name (이미 존재)"
    return
  fi
  echo "+ ruleset $name"
  if $apply; then
    gh api --method POST "repos/$repo/rulesets" --input - <<< "$payload" >/dev/null
  fi
}

develop_ruleset=$(cat <<'JSON'
{
  "name": "protect-develop",
  "target": "branch",
  "enforcement": "active",
  "bypass_actors": [
    {
      "actor_id": 5,
      "actor_type": "RepositoryRole",
      "bypass_mode": "always"
    }
  ],
  "conditions": {
    "ref_name": {
      "include": ["refs/heads/develop"],
      "exclude": []
    }
  },
  "rules": [
    { "type": "deletion" },
    { "type": "non_fast_forward" },
    {
      "type": "pull_request",
      "parameters": {
        "required_approving_review_count": 1,
        "dismiss_stale_reviews_on_push": false,
        "require_code_owner_review": false,
        "require_last_push_approval": false,
        "required_review_thread_resolution": false
      }
    },
    {
      "type": "required_status_checks",
      "parameters": {
        "strict_required_status_checks_policy": false,
        "do_not_enforce_on_create": false,
        "required_status_checks": [
          { "context": "branch-name-check", "integration_id": 15368 },
          { "context": "commit-lint", "integration_id": 15368 },
          { "context": "build", "integration_id": 15368 }
        ]
      }
    }
  ]
}
JSON
)

main_ruleset=$(cat <<'JSON'
{
  "name": "protect-main",
  "target": "branch",
  "enforcement": "active",
  "bypass_actors": [
    {
      "actor_id": 5,
      "actor_type": "RepositoryRole",
      "bypass_mode": "always"
    }
  ],
  "conditions": {
    "ref_name": {
      "include": ["refs/heads/main"],
      "exclude": []
    }
  },
  "rules": [
    { "type": "deletion" },
    { "type": "non_fast_forward" },
    {
      "type": "pull_request",
      "parameters": {
        "required_approving_review_count": 1,
        "dismiss_stale_reviews_on_push": false,
        "require_code_owner_review": false,
        "require_last_push_approval": false,
        "required_review_thread_resolution": false
      }
    },
    {
      "type": "required_status_checks",
      "parameters": {
        "strict_required_status_checks_policy": false,
        "do_not_enforce_on_create": false,
        "required_status_checks": [
          { "context": "main-only-from-develop", "integration_id": 15368 },
          { "context": "build", "integration_id": 15368 }
        ]
      }
    }
  ]
}
JSON
)

ensure_ruleset "protect-develop" "$develop_ruleset"
ensure_ruleset "protect-main" "$main_ruleset"
