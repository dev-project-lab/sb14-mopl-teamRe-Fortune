resource "aws_ecr_repository" "app" {
  name                 = local.name
  image_tag_mutability = "IMMUTABLE" # 태그가 커밋 번호라 덮어쓸 일이 없다
  force_delete         = true        # 끌 때 이미지가 남아 있어도 지운다
  image_scanning_configuration { scan_on_push = true }
}

resource "aws_ecr_lifecycle_policy" "app" {
  repository = aws_ecr_repository.app.name
  policy = jsonencode({ rules = [{
    rulePriority = 1
    description  = "최근 10개만 남긴다"
    selection    = { tagStatus = "any", countType = "imageCountMoreThan", countNumber = 10 }
    action       = { type = "expire" }
  }] })
}

resource "aws_lb" "main" {
  name            = local.name
  subnets         = aws_subnet.public[*].id
  security_groups = [aws_security_group.this["alb"].id]
  idle_timeout    = 300 # SSE와 WebSocket 연결이 60초마다 끊기지 않게 한다
}

resource "aws_lb_target_group" "app" {
  name                 = local.name
  vpc_id               = aws_vpc.main.id
  target_type          = "ip"
  port                 = 8080
  protocol             = "HTTP"
  deregistration_delay = 30
  health_check {
    path                = "/actuator/health"
    interval            = 15
    timeout             = 10
    healthy_threshold   = 2
    unhealthy_threshold = 4
  }
}

resource "aws_lb_listener" "http" { # 도메인이 생기면 443을 더하고 여기서는 443으로 넘긴다
  load_balancer_arn = aws_lb.main.arn
  port              = 80
  protocol          = "HTTP"
  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.app.arn
  }
}

resource "aws_cloudwatch_log_group" "app" {
  name              = "/ecs/${local.name}"
  retention_in_days = 7
}

resource "aws_ecs_cluster" "main" {
  name = local.name
}

# 앱의 설정. 바꾸면 다음 배포부터 적용된다. 이미지는 배포할 때 scripts/deploy-ecs.sh가 채운다
resource "aws_ecs_task_definition" "app" {
  family                   = local.name
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = 512
  memory                   = 2048
  execution_role_arn       = aws_iam_role.task["execution"].arn
  task_role_arn            = aws_iam_role.task["app"].arn
  container_definitions = jsonencode([{
    name         = local.name
    image        = "${aws_ecr_repository.app.repository_url}:none"
    essential    = true
    portMappings = [{ containerPort = 8080 }]
    environment = [
      { name = "SPRING_PROFILES_ACTIVE", value = "prod" },
      { name = "DB_URL", value = "jdbc:postgresql://${aws_db_instance.main.endpoint}/${aws_db_instance.main.db_name}" },
      { name = "DB_USERNAME", value = aws_db_instance.main.username },
      { name = "REDIS_HOST", value = var.redis ? aws_elasticache_cluster.main[0].cache_nodes[0].address : "none" }, # 값이 없으면 앱이 켜지지 않는다
      { name = "MANAGEMENT_HEALTH_REDIS_ENABLED", value = tostring(var.redis) },
    ]
    secrets = [{ name = "DB_PASSWORD", valueFrom = aws_ssm_parameter.db_password.arn }]
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.app.name
        awslogs-region        = data.aws_region.here.region
        awslogs-stream-prefix = "app"
      }
    }
  }])
}

resource "aws_ecs_service" "app" {
  name                              = local.name
  cluster                           = aws_ecs_cluster.main.id
  task_definition                   = aws_ecs_task_definition.app.arn
  desired_count                     = 0 # 처음에는 이미지가 없다. 첫 배포가 1로 올린다
  launch_type                       = "FARGATE"
  health_check_grace_period_seconds = 240
  network_configuration {
    subnets          = aws_subnet.public[*].id
    security_groups  = [aws_security_group.this["app"].id]
    assign_public_ip = true
  }
  load_balancer {
    target_group_arn = aws_lb_target_group.app.arn
    container_name   = local.name
    container_port   = 8080
  }
  deployment_circuit_breaker { # 새 버전이 켜지지 않으면 이전 버전으로 되돌린다
    enable   = true
    rollback = true
  }
  lifecycle { ignore_changes = [task_definition, desired_count] } # 이 둘은 배포가 바꾼다
  depends_on = [aws_lb_listener.http, aws_iam_role_policy.execution, aws_iam_role_policy_attachment.execution]
}
