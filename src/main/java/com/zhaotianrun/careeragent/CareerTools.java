package com.zhaotianrun.careeragent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class CareerTools {

    private final ObjectMapper objectMapper;

    public CareerTools(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String analyzeSkillGap(String targetRole, String currentSkills) {
        List<String> required = requiredSkills(targetRole);
        String normalized = currentSkills.toLowerCase(Locale.ROOT);
        List<String> matched = required.stream()
                .filter(skill -> containsSkill(normalized, skill))
                .toList();
        List<String> missing = required.stream()
                .filter(skill -> !matched.contains(skill))
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("targetRole", targetRole);
        result.put("matchedSkills", matched);
        result.put("priorityGaps", missing);
        result.put("matchRate", Math.round(matched.size() * 100.0 / required.size()) + "%");
        return toJson(result);
    }

    public String buildLearningPlan(List<String> missingSkills, int weeklyHours, int weeks) {
        List<String> topics = new ArrayList<>();
        if (missingSkills != null) {
            topics.addAll(missingSkills);
        }
        for (String followUp : List.of("项目实战", "面试复盘", "投递优化")) {
            if (!topics.contains(followUp)) {
                topics.add(followUp);
            }
        }
        List<Map<String, Object>> phases = new ArrayList<>();
        int phaseCount = Math.min(Math.max(2, topics.size()), 4);
        int weeksPerPhase = Math.max(1, weeks / phaseCount);

        for (int i = 0; i < phaseCount; i++) {
            int start = i * weeksPerPhase + 1;
            int end = i == phaseCount - 1 ? weeks : Math.min(weeks, (i + 1) * weeksPerPhase);
            String topic = topics.get(i % topics.size());
            Map<String, Object> phase = new LinkedHashMap<>();
            phase.put("weeks", "第 " + start + "-" + end + " 周");
            phase.put("focus", topic);
            phase.put("weeklyHours", weeklyHours);
            phase.put("deliverable", deliverableFor(topic));
            phases.add(phase);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("durationWeeks", weeks);
        result.put("weeklyHours", weeklyHours);
        result.put("phases", phases);
        return toJson(result);
    }

    public List<String> extractGaps(String skillGapJson) {
        try {
            List<String> gaps = new ArrayList<>();
            objectMapper.readTree(skillGapJson)
                    .path("priorityGaps")
                    .forEach(item -> gaps.add(item.asText()));
            return gaps;
        } catch (JsonProcessingException exception) {
            return List.of("Java 基础", "Spring Boot", "SQL");
        }
    }

    private List<String> requiredSkills(String role) {
        String value = role.toLowerCase(Locale.ROOT);
        if (value.contains("测试")) {
            return List.of("测试用例设计", "接口测试", "SQL", "Java 基础", "Git", "问题定位");
        }
        if (value.contains("ai") || value.contains("智能体") || value.contains("人工智能")) {
            return List.of("Java 基础", "HTTP/JSON", "提示词设计", "工具调用", "Spring Boot", "Git");
        }
        if (value.contains("前端")) {
            return List.of("HTML/CSS", "JavaScript", "Vue", "HTTP/JSON", "Git", "接口联调");
        }
        return List.of("Java 基础", "面向对象", "Spring Boot", "MySQL/SQL", "REST API", "Git", "单元测试");
    }

    private boolean containsSkill(String normalized, String skill) {
        Set<String> aliases = new LinkedHashSet<>();
        aliases.add(skill.toLowerCase(Locale.ROOT));
        Map<String, List<String>> aliasMap = Map.of(
                "mysql/sql", List.of("mysql", "sql", "navicat"),
                "java 基础", List.of("java"),
                "面向对象", List.of("java", "c++"),
                "spring boot", List.of("springboot", "spring boot"),
                "rest api", List.of("rest", "接口", "spring boot"),
                "http/json", List.of("http", "json", "接口"),
                "git", List.of("git", "github"),
                "单元测试", List.of("junit", "测试")
        );
        aliases.addAll(aliasMap.getOrDefault(skill.toLowerCase(Locale.ROOT), List.of()));
        return aliases.stream().anyMatch(normalized::contains);
    }

    private String deliverableFor(String topic) {
        if (topic.contains("SQL") || topic.contains("MySQL")) {
            return "完成 20 道 SQL 练习，并为项目补充数据库设计说明";
        }
        if (topic.contains("测试")) {
            return "为现有项目编写测试用例和自动化测试";
        }
        if (topic.contains("Git")) {
            return "使用分支、提交和 README 完成一次规范化项目迭代";
        }
        if (topic.contains("Spring")) {
            return "完成一个包含表单、接口和异常处理的 Spring Boot 小功能";
        }
        if (topic.contains("项目")) {
            return "完成一个可运行的小功能，补充 README、测试和 Git 提交记录";
        }
        if (topic.contains("面试")) {
            return "整理项目讲解稿，并完成 2 次常见技术问题模拟回答";
        }
        if (topic.contains("投递")) {
            return "按岗位关键词调整简历，建立投递记录并复盘反馈";
        }
        if (topic.contains("接口") || topic.contains("HTTP") || topic.contains("REST")) {
            return "设计并调试 3 个 REST 接口，记录请求和响应示例";
        }
        return "完成知识笔记、代码练习和一个可展示的小功能";
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("工具结果序列化失败", exception);
        }
    }
}
