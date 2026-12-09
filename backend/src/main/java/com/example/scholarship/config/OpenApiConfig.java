package com.example.scholarship.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI 配置（套餐 B）：
 * 1. 文档地址 /swagger-ui/index.html，JSON /v3/api-docs；
 * 2. 统一 Bearer JWT 鉴权方案，Swagger 页右上角 Authorize 粘贴登录返回的 token；
 * 3. 拦截器只拦 /api/**，文档路径不需要登录，也不进前端菜单。
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI scholarshipOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("奖助学金评审流程管理系统 API")
                        .version("1.0.0")
                        .description("3 个角色 / 12 张表 / 41 个接口。"
                                + "除 POST /api/auth/login 外均需在 Authorize 中填入 Bearer token；"
                                + "业务异常统一返回 code != 0，HTTP 状态码与 code 一致。"))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
