#!/bin/sh
# AWS 서버를 켜고 끈다. 켜 둔 시간만큼 비용이 나간다. 설명: docs/operations.md
# 사용법: sh scripts/aws.sh on | off
set -eu
cd "$(dirname "$0")/../infra"
export AWS_PROFILE="${AWS_PROFILE:-mopl}" AWS_REGION=ap-southeast-2 AWS_PAGER=""
case "${1:-}" in on | off) ;; *) echo "사용법: sh scripts/aws.sh on | off"; exit 1 ;; esac

bucket=mopl-tfstate-$(aws sts get-caller-identity --query Account --output text) # 무엇을 만들었는지 적어 두는 곳. 끌 때도 지우지 않는다
if [ "$1" = on ] && ! aws s3api head-bucket --bucket "$bucket" 2> /dev/null; then
  aws s3api create-bucket --bucket "$bucket" --create-bucket-configuration LocationConstraint=$AWS_REGION > /dev/null
  aws s3api put-bucket-versioning --bucket "$bucket" --versioning-configuration Status=Enabled
fi
terraform init -input=false -reconfigure -backend-config="bucket=$bucket" > /dev/null

if [ "$1" = on ]; then
  terraform apply
  gh variable set APP_URL --body "$(terraform output -raw APP_URL)"
  gh variable set AWS_DEPLOY_ROLE_ARN --body "$(terraform output -raw AWS_DEPLOY_ROLE_ARN)"
  gh workflow run build.yml --ref main
  echo "✅ 켰습니다. main을 배포하는 중입니다: $(terraform output -raw APP_URL)"
else
  terraform plan -destroy
  printf '위의 것을 모두 지울까요? DB 내용도 사라집니다. (yes): '
  read -r answer
  [ "$answer" = yes ] || { echo "취소했습니다."; exit 1; }
  names=$(gh variable list --json name --jq '.[].name')
  case "$names" in *AWS_DEPLOY_ROLE_ARN*) gh variable delete AWS_DEPLOY_ROLE_ARN ;; esac # 먼저 지워 새 배포가 시작되지 않게 한다
  terraform destroy -auto-approve
  echo "✅ 껐습니다. 다시 켜기: sh scripts/aws.sh on"
fi
