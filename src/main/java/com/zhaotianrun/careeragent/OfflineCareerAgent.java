package com.zhaotianrun.careeragent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class OfflineCareerAgent {

    private final CareerTools tools;
    private final ObjectMapper objectMapper;

    public OfflineCareerAgent(CareerTools tools, ObjectMapper objectMapper) {
        this.tools = tools;
        this.objectMapper = objectMapper;
    }

    public AgentResult run(CareerRequest request, String mode) {
        String gapJson = tools.analyzeSkillGap(request.getTargetRole(), request.getCurrentSkills());
        List<String> gaps = tools.extractGaps(gapJson);
        String planJson = tools.buildLearningPlan(gaps, request.getWeeklyHours(), request.getWeeks());

        List<ToolTrace> traces = List.of(
                new ToolTrace("analyze_skill_gap", "分析岗位技能要求与当前技能的差距", gapJson),
                new ToolTrace("build_learning_plan", "根据技能缺口生成分阶段学习计划", planJson)
        );
        return new AgentResult(mode, formatAnswer(request, gapJson, planJson), traces);
    }

    private String formatAnswer(CareerRequest request, String gapJson, String planJson) {
        try {
            JsonNode gap = objectMapper.readTree(gapJson);
            JsonNode plan = objectMapper.readTree(planJson);
            String matched = values(gap.path("matchedSkills"));
            String missing = values(gap.path("priorityGaps"));
            List<String> phases = new ArrayList<>();
            for (JsonNode phase : plan.path("phases")) {
                phases.add(phase.path("weeks").asText() + "：" + phase.path("focus").asText()
                        + "；成果：" + phase.path("deliverable").asText());
            }
            return """
                    目标岗位：%s
                    当前匹配度：%s
                    已具备基础：%s
                    优先补齐：%s

                    %s 周行动计划（每周 %s 小时）：
                    %s

                    建议：每个阶段都保留 GitHub 提交记录，并把可运行成果写进 README；投递时同步复盘项目设计和遇到的问题。
                    """.formatted(
                    request.getTargetRole(),
                    gap.path("matchRate").asText(),
                    matched.isBlank() ? "暂无明确匹配项" : matched,
                    missing.isBlank() ? "项目复盘与面试表达" : missing,
                    request.getWeeks(),
                    request.getWeeklyHours(),
                    phases.stream().map(item -> "• " + item).collect(Collectors.joining("\n"))
            );
        } catch (JsonProcessingException exception) {
            return "已完成技能差距分析和学习计划生成，请查看下方工具调用轨迹。";
        }
    }

    private String values(JsonNode array) {
        List<String> result = new ArrayList<>();
        array.forEach(node -> result.add(node.asText()));
        return String.join("、", result);
    }
}

