# 1차 MVP 서버 구성. 그림은 문서 사이트의 인프라 탭, 쓰는 법은 docs/operations.md에 있다
terraform {
  required_version = ">= 1.11" # 비밀번호를 상태 파일에 남기지 않는 기능(ephemeral, _wo)이 필요하다
  required_providers {
    aws    = { source = "hashicorp/aws", version = "~> 6.0" }
    random = { source = "hashicorp/random", version = "~> 3.7" }
  }
  backend "s3" { # 버킷 이름은 init할 때 넣는다
    key          = "prod.tfstate"
    region       = "ap-southeast-2"
    use_lockfile = true # 두 사람이 동시에 바꾸지 못하게 막는다
  }
}

provider "aws" {
  region = "ap-southeast-2" # 계정 정책 때문에 서울은 쓸 수 없다
  default_tags { tags = { Project = "mopl" } }
}

locals {
  name = "mopl" # 같은 계정에 다른 프로젝트가 있어 모든 이름을 이것으로 시작한다
  ssm  = "/mopl/prod"
}

variable "redis" {
  description = "Redis를 쓰는 기능이 생기면 true로 바꾼다. 꺼 두면 만들지 않고 상태 확인에서도 뺀다"
  type        = bool
  default     = false
}

data "aws_caller_identity" "me" {}
data "aws_region" "here" {}
data "aws_availability_zones" "all" { state = "available" }
