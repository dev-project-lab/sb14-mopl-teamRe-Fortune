package com.sprint.mopl.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class SwaggerConfig {

    private static final String TOKEN = "accessToken";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
            .info(new Info()
                .title("모두의 플리 API")
                .description("모두의 플리 프로젝트의 Swagger API 문서")
                .version("v1"))
            // 모든 API에 자물쇠 표시. 로그인이 필요 없는 API는 XxxApi 메서드에 @SecurityRequirements 를 붙인다
            .components(new Components().addSecuritySchemes(TOKEN,
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList(TOKEN));
    }
}
