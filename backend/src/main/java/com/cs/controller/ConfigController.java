package com.cs.controller;

import com.cs.entity.LlmConfig;
import com.cs.entity.Result;
import com.cs.service.LlmConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/config")
@Slf4j
public class ConfigController {
    private final LlmConfigService llmConfigService;

    @GetMapping("/enabled")
    public Result getConfigEnabled() {
        return Result.success(llmConfigService.lambdaQuery().eq(LlmConfig::getEnable, true).list());
    }

    @GetMapping
    public Result getAllConfig() {
        return Result.success(llmConfigService.list());
    }

    @PostMapping
    public Result updateConfig(@RequestBody LlmConfig llmConfig) {
        log.info("insertOrUpdate llmConfig: {}", llmConfig);
        return Result.success(llmConfigService.getBaseMapper().insertOrUpdate(llmConfig));
    }

    @DeleteMapping
    public Result deleteConfig(@RequestParam("id") Integer id) {
        return Result.success(llmConfigService.removeById(id));
    }
}
