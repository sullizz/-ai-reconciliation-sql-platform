package com.jd.reconciliation.controller;

import com.jd.reconciliation.common.Result;
import com.jd.reconciliation.dto.ContinueChatRequest;
import com.jd.reconciliation.dto.GenerateSqlRequest;
import com.jd.reconciliation.dto.GenerateSqlResponse;
import com.jd.reconciliation.service.AiService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * AI服务控制器
 *
 * @author reconciliation-platform
 */
@Validated
@RestController
@RequestMapping("/ai")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    /**
     * 生成SQL（首次）
     */
    @PostMapping("/generate-sql")
    public Result<GenerateSqlResponse> generateSql(@Valid @RequestBody GenerateSqlRequest request) {
        try {
            GenerateSqlResponse response = aiService.generateSql(request, "system");
            return Result.ok(response);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            return Result.fail("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 继续对话
     */
    @PostMapping("/continue-chat")
    public Result<GenerateSqlResponse> continueChat(@Valid @RequestBody ContinueChatRequest request) {
        try {
            GenerateSqlResponse response = aiService.continueChat(request);
            return Result.ok(response);
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }
}
