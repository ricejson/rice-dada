package com.rice.dada.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.*;

@Configuration
public class WebConfig {
    @Bean
    Jackson2ObjectMapperBuilderCustomizer longAsString() {
        return builder -> builder.serializerByType(Long.class, ToStringSerializer.instance);
    }

    @Bean
    OpenAPI openAPI() {
        Info info = new Info();
        info.setTitle("米饭答答 API");
        info.setVersion("1.0");
        info.setDescription("先使用用户登录接口建立 Session，再测试其他接口。写操作要求同源，前端通过 /api 代理访问。");
        OpenAPI openAPI = new OpenAPI();
        openAPI.setInfo(info);
        return openAPI;
    }
}
