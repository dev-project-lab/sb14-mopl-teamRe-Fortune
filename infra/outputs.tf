# GitHub 저장소 변수에 넣는 값. AWS_DEPLOY_ROLE_ARN이 있어야 배포가 켜진다
output "AWS_DEPLOY_ROLE_ARN" { value = aws_iam_role.deploy.arn }
output "APP_URL" { value = "http://${aws_lb.main.dns_name}" }
