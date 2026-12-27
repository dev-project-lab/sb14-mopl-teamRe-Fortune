#!/usr/bin/env bash
# ECS에 새 이미지를 배포하고 끝날 때까지 기다린다. 실패하면 ECS가 이전 버전으로 되돌리고, 여기서는 1로 끝난다.
# 사용법: scripts/deploy-ecs.sh 이미지주소:태그
set -euo pipefail
image=$1 name=mopl
service() { aws ecs describe-services --cluster $name --services $name --query 'services[0]' --output json; }

# Terraform이 만든 설정의 최신 버전을 가져와 이미지만 바꾼다
task=$(aws ecs describe-task-definition --task-definition $name --query taskDefinition --output json | jq -c --arg image "$image" \
  '.containerDefinitions[0].image = $image
   | {family, taskRoleArn, executionRoleArn, networkMode, containerDefinitions, volumes, requiresCompatibilities, cpu, memory}')
arn=$(aws ecs register-task-definition --cli-input-json "$task" --query taskDefinition.taskDefinitionArn --output text)
count=$(service | jq '[.desiredCount, 1] | max') # 적어도 1대. 더 늘려 두었으면 그대로 둔다
aws ecs update-service --cluster $name --service $name --task-definition "$arn" --desired-count "$count" > /dev/null
echo "배포 시작: ${arn##*/}, ${count}대"

for ((i = 0; i < 80; i++)); do # 최대 20분. 되돌리는 시간까지 넉넉히 잡는다
  sleep "${DEPLOY_POLL_SECONDS:-15}"
  now=$(service)
  state=$(jq -r --arg arn "$arn" '[.deployments[] | select(.taskDefinition == $arn)][0].rolloutState // "GONE"' <<< "$now")
  echo "$state"
  case $state in
    COMPLETED) exit 0 ;;
    FAILED | GONE) break ;;
  esac
done
echo "::error::새 버전이 정상으로 켜지지 않았습니다. 앱 로그는 CloudWatch의 /ecs/$name 에 있습니다."
jq -r '.events[:10][] | .message' <<< "$now"
exit 1
