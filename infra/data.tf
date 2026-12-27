# DB 비밀번호는 여기서 만들어 Parameter Store에만 둔다. 코드와 상태 파일에는 남지 않는다
ephemeral "random_password" "db" {
  length  = 32
  special = false
}

resource "aws_ssm_parameter" "db_password" {
  name             = "${local.ssm}/DB_PASSWORD"
  type             = "SecureString"
  value_wo         = ephemeral.random_password.db.result
  value_wo_version = 1 # 비밀번호를 바꾸려면 아래 password_wo_version과 함께 1씩 올리고, 앱을 다시 배포한다
}

ephemeral "aws_ssm_parameter" "db_password" { # 저장된 값을 다시 읽어 DB와 항상 같은 값이 되게 한다
  arn = aws_ssm_parameter.db_password.arn
}

resource "aws_db_subnet_group" "main" {
  name       = local.name
  subnet_ids = aws_subnet.private[*].id
}

resource "aws_db_instance" "main" {
  identifier              = local.name
  engine                  = "postgres"
  engine_version          = "15" # compose.yaml과 같은 버전
  instance_class          = "db.t4g.micro"
  allocated_storage       = 20
  storage_type            = "gp3"
  storage_encrypted       = true
  db_name                 = local.name
  username                = local.name
  password_wo             = ephemeral.aws_ssm_parameter.db_password.value
  password_wo_version     = 1
  db_subnet_group_name    = aws_db_subnet_group.main.name
  vpc_security_group_ids  = [aws_security_group.this["db"].id]
  publicly_accessible     = false
  backup_retention_period = 0    # 테스트 기간에만 켜고 통째로 지우므로 백업하지 않는다
  skip_final_snapshot     = true # 끄면 DB 내용도 사라진다
}

resource "aws_elasticache_subnet_group" "main" {
  count      = var.redis ? 1 : 0
  name       = local.name
  subnet_ids = aws_subnet.private[*].id
}

resource "aws_elasticache_cluster" "main" {
  count              = var.redis ? 1 : 0
  cluster_id         = local.name
  engine             = "redis"
  engine_version     = "7.1"
  node_type          = "cache.t4g.micro"
  num_cache_nodes    = 1
  subnet_group_name  = aws_elasticache_subnet_group.main[0].name
  security_group_ids = [aws_security_group.this["redis"].id]
}
