package com.sprint.mopl.common.config;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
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

    // Swagger 문서에서 유효성 검증 제약 조건을 숨긴다. (실제 Validation 검증 동작 영향 X)
    @Bean
    public OpenApiCustomizer hideValidationDetails() {
        return openApi -> openApi.getComponents().getSchemas().values().forEach(rawSchema -> {
            if (((Schema<?>)rawSchema).getProperties() == null) {
                return;
            }
            ((Schema<?>)rawSchema).getProperties().values().forEach(property -> {
                property.setMinLength(null);
                property.setMaxLength(null);
                property.setPattern(null);
                if ("email".equals(property.getFormat())) {
                    property.setFormat(null);
                }
            });
        });
    }
}
