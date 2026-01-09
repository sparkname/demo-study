package com.lin.stockservice.service;

import com.lin.stockservice.entity.AiFaq;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.AiFaqMapper;
import com.lin.stockservice.mapper.TaskMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 智能助手服务
 * 提供智能定价、NLP自动填单、智能客服功能
 */
@Service
public class AiService {

    @Autowired
    private AiFaqMapper faqMapper;

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    // 基础费用常量
    private static final double BASE_PRICE = 2.0; // 基础价格
    private static final double PRICE_PER_KM = 1.5; // 每公里费用
    private static final double PEAK_HOUR_MULTIPLIER = 1.3; // 高峰期系数
    private static final double BAD_WEATHER_MULTIPLIER = 1.5; // 恶劣天气系数

    /**
     * 🎯 智能定价建议
     * 根据距离、时间、描述等因素计算建议价格
     */
    public Map<String, Object> suggestPricing(String description, Map<String, Object> startPoint,
            Map<String, Object> endPoint, String category) {
        Map<String, Object> result = new HashMap<>();
        List<String> factors = new ArrayList<>();

        double basePrice = BASE_PRICE;
        double minPrice = basePrice;
        double maxPrice = basePrice + 2.0;

        // 计算距离因素
        double distance = 0;
        if (startPoint != null && endPoint != null) {
            Double startLat = getDouble(startPoint, "latitude");
            Double startLon = getDouble(startPoint, "longitude");
            Double endLat = getDouble(endPoint, "latitude");
            Double endLon = getDouble(endPoint, "longitude");

            if (startLat != null && startLon != null && endLat != null && endLon != null) {
                distance = calculateDistance(startLat, startLon, endLat, endLon);
                double distancePrice = distance * PRICE_PER_KM;
                minPrice += distancePrice * 0.8;
                maxPrice += distancePrice * 1.2;
                factors.add(String.format("距离 %.1f km", distance));
            }
        }

        // 时间因素（高峰期判断）
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        boolean isPeakHour = (hour >= 11 && hour <= 13) || (hour >= 17 && hour <= 19);
        if (isPeakHour) {
            minPrice *= PEAK_HOUR_MULTIPLIER;
            maxPrice *= PEAK_HOUR_MULTIPLIER;
            factors.add("🔥 用餐高峰期");
        }

        // 根据描述分析任务复杂度
        String desc = description != null ? description.toLowerCase() : "";
        if (desc.contains("急") || desc.contains("紧急") || desc.contains("马上")) {
            minPrice *= 1.2;
            maxPrice *= 1.3;
            factors.add("⚡ 紧急任务");
        }
        if (desc.contains("重") || desc.contains("大件") || desc.contains("多")) {
            minPrice *= 1.1;
            maxPrice *= 1.2;
            factors.add("📦 大件物品");
        }

        // 分类权重调整
        if ("EXPRESS".equals(category)) {
            factors.add("📮 快递代取");
        } else if ("FOOD".equals(category)) {
            factors.add("🍜 代买餐食");
        } else if ("ERRAND".equals(category)) {
            factors.add("🏃 跑腿服务");
            minPrice *= 1.1;
            maxPrice *= 1.2;
        }

        // 兜底：确保价格在合理范围
        minPrice = Math.max(2.0, Math.round(minPrice * 10) / 10.0);
        maxPrice = Math.max(minPrice + 1.0, Math.round(maxPrice * 10) / 10.0);
        maxPrice = Math.min(50.0, maxPrice);

        result.put("success", true);
        result.put("suggestedMin", minPrice);
        result.put("suggestedMax", maxPrice);
        result.put("suggestedPrice", (minPrice + maxPrice) / 2);
        result.put("factors", factors);
        result.put("tips", generatePricingTips(minPrice, maxPrice));

        return result;
    }

    /**
     * 🗣️ NLP 自动填单
     * 从自然语言中提取任务信息
     */
    public Map<String, Object> parseTaskFromText(String text) {
        Map<String, Object> result = new HashMap<>();

        if (text == null || text.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请输入任务描述");
            return result;
        }

        String input = text.trim();

        // 智能分类
        String category = detectCategory(input);

        // 提取标题（简化描述）
        String title = generateTitle(input, category);

        // 提取时间信息
        Map<String, Object> timeInfo = extractTimeInfo(input);

        // 提取地点信息
        List<String> locations = extractLocations(input);

        // 提取物品信息
        String itemInfo = extractItemInfo(input);

        result.put("success", true);
        result.put("title", title);
        result.put("description", input);
        result.put("category", category);
        result.put("categoryText", getCategoryText(category));
        result.put("deadline", timeInfo.get("deadline"));
        result.put("deadlineText", timeInfo.get("text"));
        result.put("locations", locations);
        result.put("location", locations.isEmpty() ? "" : String.join(" → ", locations));
        result.put("itemInfo", itemInfo);
        result.put("confidence", calculateConfidence(title, category, locations));

        return result;
    }

    /**
     * 💬 智能客服问答
     * 基于 FAQ 知识库的 RAG 问答
     */
    public Map<String, Object> chat(String question, String conversationId) {
        Map<String, Object> result = new HashMap<>();

        if (question == null || question.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请输入您的问题");
            return result;
        }

        String input = question.trim();

        // 提取关键词
        List<String> keywords = extractKeywords(input);

        // 搜索匹配的 FAQ
        AiFaq matchedFaq = null;
        for (String keyword : keywords) {
            List<AiFaq> faqs = faqMapper.searchByKeyword(keyword, 3);
            if (!faqs.isEmpty()) {
                matchedFaq = faqs.get(0);
                break;
            }
        }

        if (matchedFaq != null) {
            // 命中 FAQ
            faqMapper.incrementHitCount(matchedFaq.getId());

            result.put("success", true);
            result.put("answer", matchedFaq.getAnswer());
            result.put("category", matchedFaq.getCategory());
            result.put("matchedQuestion", matchedFaq.getQuestion());

            // 获取相关问题
            List<AiFaq> relatedFaqs = faqMapper.getByCategory(matchedFaq.getCategory());
            List<String> relatedQuestions = new ArrayList<>();
            for (AiFaq faq : relatedFaqs) {
                if (!faq.getId().equals(matchedFaq.getId()) && relatedQuestions.size() < 3) {
                    relatedQuestions.add(faq.getQuestion());
                }
            }
            result.put("relatedQuestions", relatedQuestions);

        } else {
            // 未匹配到 FAQ，使用默认回复
            result.put("success", true);
            result.put("answer", generateDefaultAnswer(input));
            result.put("category", "OTHER");
            result.put("relatedQuestions", List.of(
                    "怎么提现？",
                    "怎么发布任务？",
                    "怎么抢单？"));
        }

        result.put("conversationId", conversationId != null ? conversationId : UUID.randomUUID().toString());

        return result;
    }

    // ==================== 辅助方法 ====================

    private Double getDouble(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return null;
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // 地球半径（公里）
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private String generatePricingTips(double minPrice, double maxPrice) {
        if (maxPrice < 5) {
            return "💡 轻松任务，定价亲民更容易被接单";
        } else if (maxPrice < 10) {
            return "💡 适中定价，预计很快会有人接单";
        } else {
            return "💡 较高赏金，可吸引更多优质猎人";
        }
    }

    private String detectCategory(String input) {
        String lower = input.toLowerCase();
        if (lower.contains("快递") || lower.contains("驿站") || lower.contains("取件") || lower.contains("包裹")) {
            return "EXPRESS";
        }
        if (lower.contains("吃") || lower.contains("饭") || lower.contains("食堂") || lower.contains("外卖")
                || lower.contains("餐")) {
            return "FOOD";
        }
        if (lower.contains("打印") || lower.contains("复印") || lower.contains("文件")) {
            return "PRINT";
        }
        if (lower.contains("买") || lower.contains("购")) {
            return "SHOPPING";
        }
        return "ERRAND";
    }

    private String getCategoryText(String category) {
        return switch (category) {
            case "EXPRESS" -> "快递代取";
            case "FOOD" -> "代买餐食";
            case "PRINT" -> "打印服务";
            case "SHOPPING" -> "代购商品";
            case "ERRAND" -> "跑腿服务";
            default -> "其他";
        };
    }

    private String generateTitle(String input, String category) {
        // 生成简洁标题
        String prefix = switch (category) {
            case "EXPRESS" -> "代取快递";
            case "FOOD" -> "代买餐食";
            case "PRINT" -> "代打印";
            case "SHOPPING" -> "代购";
            default -> "帮忙跑腿";
        };

        // 提取关键信息作为标题补充
        if (input.length() <= 15) {
            return input;
        }

        // 截取前15个字符
        return input.substring(0, Math.min(15, input.length())) + "...";
    }

    private Map<String, Object> extractTimeInfo(String input) {
        Map<String, Object> result = new HashMap<>();
        LocalDateTime deadline = null;
        String text = "";

        LocalDateTime now = LocalDateTime.now();

        if (input.contains("今天") || input.contains("今晚")) {
            deadline = now.toLocalDate().atTime(22, 0);
            text = "今天 22:00 前";
        } else if (input.contains("明天")) {
            deadline = now.plusDays(1).toLocalDate().atTime(18, 0);
            text = "明天 18:00 前";
        } else if (input.contains("后天")) {
            deadline = now.plusDays(2).toLocalDate().atTime(18, 0);
            text = "后天 18:00 前";
        } else if (input.contains("下午")) {
            deadline = now.toLocalDate().atTime(18, 0);
            text = "今天下午 18:00 前";
        } else if (input.contains("上午") || input.contains("中午")) {
            deadline = now.toLocalDate().atTime(12, 0);
            text = "今天 12:00 前";
        } else if (input.contains("马上") || input.contains("立刻") || input.contains("急")) {
            deadline = now.plusHours(2);
            text = "2小时内";
        }

        // 提取具体时间（如：下午3点）
        Pattern timePattern = Pattern.compile("(\\d{1,2})[:：点时]");
        Matcher matcher = timePattern.matcher(input);
        if (matcher.find()) {
            int hour = Integer.parseInt(matcher.group(1));
            if (input.contains("下午") && hour < 12) {
                hour += 12;
            }
            deadline = now.toLocalDate().atTime(hour, 0);
            text = String.format("今天 %02d:00 前", hour);
        }

        if (deadline == null) {
            // 默认2小时后
            deadline = now.plusHours(2);
            text = "2小时内";
        }

        result.put("deadline", deadline.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        result.put("text", text);
        return result;
    }

    private List<String> extractLocations(String input) {
        List<String> locations = new ArrayList<>();

        // 常见地点关键词
        String[] locationKeywords = {
                "食堂", "图书馆", "宿舍", "教学楼", "体育馆", "操场",
                "驿站", "菜鸟驿站", "快递点", "超市", "便利店",
                "门口", "楼下", "号楼", "栋"
        };

        // 简单的地点提取
        for (String keyword : locationKeywords) {
            if (input.contains(keyword)) {
                // 尝试提取完整地点名称
                int idx = input.indexOf(keyword);
                int start = Math.max(0, idx - 5);
                int end = Math.min(input.length(), idx + keyword.length() + 3);
                String location = input.substring(start, end).trim();

                // 清理地点字符串
                location = location.replaceAll("^[，,。、到从去在]", "")
                        .replaceAll("[，,。、到从去在]$", "")
                        .trim();

                if (!location.isEmpty() && !locations.contains(location)) {
                    locations.add(location);
                }
            }
        }

        // 提取带数字的地点（如：6号楼、3栋）
        Pattern numPattern = Pattern.compile("(\\d+号?[楼栋])");
        Matcher matcher = numPattern.matcher(input);
        while (matcher.find()) {
            String loc = matcher.group(1);
            if (!locations.contains(loc)) {
                locations.add(loc);
            }
        }

        return locations;
    }

    private String extractItemInfo(String input) {
        // 提取物品信息
        String[] itemKeywords = { "快递", "包裹", "外卖", "饭", "餐", "水", "书", "文件", "资料" };

        for (String keyword : itemKeywords) {
            if (input.contains(keyword)) {
                return keyword;
            }
        }
        return "";
    }

    private double calculateConfidence(String title, String category, List<String> locations) {
        double confidence = 0.5;

        if (title != null && !title.isEmpty())
            confidence += 0.15;
        if (category != null && !category.equals("ERRAND"))
            confidence += 0.15;
        if (!locations.isEmpty())
            confidence += 0.2;

        return Math.min(0.95, confidence);
    }

    private List<String> extractKeywords(String input) {
        List<String> keywords = new ArrayList<>();

        // 常见问题关键词
        String[] commonKeywords = {
                "提现", "取钱", "冻结", "余额", "钱包",
                "发布", "任务", "抢单", "接单",
                "取消", "退款", "评价",
                "注册", "登录", "密码"
        };

        for (String keyword : commonKeywords) {
            if (input.contains(keyword)) {
                keywords.add(keyword);
            }
        }

        return keywords;
    }

    private String generateDefaultAnswer(String input) {
        if (input.contains("联系") || input.contains("客服") || input.contains("人工")) {
            return "如需人工服务，请拨打客服热线：400-XXX-XXXX，或在工作时间（9:00-18:00）联系在线客服。";
        }

        return "抱歉，我暂时无法理解您的问题。您可以尝试：\n" +
                "1. 换一种方式描述问题\n" +
                "2. 查看帮助中心的常见问题\n" +
                "3. 联系人工客服获取帮助";
    }
}
