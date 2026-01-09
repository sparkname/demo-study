package com.lin.stockservice.controller;

import com.lin.stockservice.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 🤖 AI 智能助手控制器
 * 提供智能定价、NLP自动填单、智能客服功能
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    /**
     * 🎯 智能定价建议
     * 根据任务描述、起终点、分类等信息，智能推荐赏金价格
     * 
     * @param body 包含 description, startPoint, endPoint, category
     * @return 推荐的价格范围和影响因素
     */
    @PostMapping("/pricing")
    public Map<String, Object> suggestPricing(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();

        try {
            String description = (String) body.get("description");
            @SuppressWarnings("unchecked")
            Map<String, Object> startPoint = (Map<String, Object>) body.get("startPoint");
            @SuppressWarnings("unchecked")
            Map<String, Object> endPoint = (Map<String, Object>) body.get("endPoint");
            String category = (String) body.get("category");

            if (description == null || description.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "请输入任务描述");
                return result;
            }

            return aiService.suggestPricing(description, startPoint, endPoint, category);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "智能定价服务暂时不可用: " + e.getMessage());
            return result;
        }
    }

    /**
     * 🗣️ NLP 自动填单
     * 从自然语言描述中智能提取任务信息
     * 
     * @param body 包含 text (自然语言输入)
     * @return 提取的任务信息 (标题、分类、地点、时间等)
     */
    @PostMapping("/parse-task")
    public Map<String, Object> parseTask(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();

        try {
            String text = (String) body.get("text");

            if (text == null || text.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "请输入任务描述");
                return result;
            }

            return aiService.parseTaskFromText(text.trim());

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "智能填单服务暂时不可用: " + e.getMessage());
            return result;
        }
    }

    /**
     * 💬 智能客服问答
     * 基于 RAG 的智能问答系统
     * 
     * @param body 包含 question (用户问题), conversationId (对话ID，可选)
     * @return 回答内容和相关问题推荐
     */
    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();

        try {
            String question = (String) body.get("question");
            String conversationId = (String) body.get("conversationId");

            if (question == null || question.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "请输入您的问题");
                return result;
            }

            return aiService.chat(question.trim(), conversationId);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "智能客服服务暂时不可用: " + e.getMessage());
            return result;
        }
    }

    /**
     * 获取常见问题列表
     */
    @GetMapping("/faq")
    public Map<String, Object> getFaqList(
            @RequestParam(required = false) String category) {

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("categories", java.util.List.of(
                Map.of("key", "WALLET", "label", "💰 钱包相关"),
                Map.of("key", "TASK", "label", "📋 任务相关"),
                Map.of("key", "ACCOUNT", "label", "👤 账号相关"),
                Map.of("key", "OTHER", "label", "❓ 其他问题")));
        result.put("hotQuestions", java.util.List.of(
                "怎么提现？",
                "钱怎么冻结了？",
                "怎么发布任务？",
                "怎么抢单？",
                "怎么取消任务？"));

        return result;
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("service", "AI Assistant");
        result.put("status", "running");
        result.put("features", java.util.List.of(
                "智能定价 (Smart Pricing)",
                "自动填单 (NLP Form Filling)",
                "智能客服 (AI Customer Service)"));
        return result;
    }
}
