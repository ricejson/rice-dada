package com.rice.dada.controller;

import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 服务健康检查接口。 */
@RestController
public class HealthController {
    @Resource
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/health")
    public BaseResponse<String> health() {
        jdbcTemplate.queryForObject("select 1", Integer.class);
        return ResultUtils.success("UP");
    }
}
