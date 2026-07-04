package com.zhaotianrun.careeragent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Component
public class OpenAiCareerAgentClient {

    private static final String INSTRUCTIONS = """
            你是面向中国大学生的软件实习规划智能体。必须按顺序工作：
            1. 先调用 analyze_skill_gap 分析技能差距；
            2. 根据工具结果调用 build_learning_plan；
            3. 最后用中文给出简洁、可执行、诚实的总结。
            不夸大用户能力，不虚构经历。最终回答应包含匹配基础、优先缺口、分阶段计划和项目产出建议。
            """;

    private final ObjectMapper objectMapper;
    private final CareerTools tools;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public OpenAiCareerAgentClient(
            ObjectMapper objectMapper,
            CareerTools tools,
            @Value("${agent.openai.api-key:}") String apiKey,
            @Value("${agent.openai.model:gpt-5.4-mini}") String model,
            @Value("${agent.openai.base-url:https://api.openai.com/v1}") String baseUrl) {
        this.objectMapper = objectMapper;
        this.tools = tools;
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public AgentResult run(CareerRequest careerRequest) throws IOException, InterruptedException {
        ArrayNode input = objectMapper.createArrayNode();
        ObjectNode userMessage = input.addObject();
        userMessage.put("role", "user");
        userMessage.put("content", "目标岗位：" + careerRequest.getTargetRole()
                + "\n当前技能：" + careerRequest.getCurrentSkills()
                + "\n每周可投入：" + careerRequest.getWeeklyHours() + " 小时"
                + "\n计划周期：" + careerRequest.getWeeks() + " 周");

        List<ToolTrace> traces = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            JsonNode response = createResponse(input);
            boolean calledTool = false;
            for (JsonNode item : response.path("output")) {
                input.add(item.deepCopy());
                if (!"function_call".equals(item.path("type").asText())) {
                    continue;
                }
                calledTool = true;
                String name = item.path("name").asText();
                JsonNode arguments = objectMapper.readTree(item.path("arguments").asText("{}"));
                String output = execute(name, arguments);
                traces.add(new ToolTrace(name, description(name), output));

                ObjectNode toolOutput = input.addObject();
                toolOutput.put("type", "function_call_output");
                toolOutput.put("call_id", item.path("call_id").asText());
                toolOutput.put("output", output);
            }
            if (!calledTool) {
                String answer = extractText(response);
                if (!answer.isBlank()) {
                    return new AgentResult("OpenAI 在线智能体（" + model + "）", answer, traces);
                }
            }
        }
        throw new IOException("智能体在限定轮次内没有生成最终回答");
    }

    private JsonNode createResponse(ArrayNode input) throws IOException, InterruptedException {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("instructions", INSTRUCTIONS);
        body.set("tools", toolDefinitions());
        body.set("input", input.deepCopy());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/responses"))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("OpenAI API 返回状态码 " + response.statusCode());
        }
        return objectMapper.readTree(response.body());
    }

    private ArrayNode toolDefinitions() {
        ArrayNode toolsNode = objectMapper.createArrayNode();

        ObjectNode gapTool = toolsNode.addObject();
        gapTool.put("type", "function");
        gapTool.put("name", "analyze_skill_gap");
        gapTool.put("description", "对比目标岗位和用户当前技能，返回已匹配技能、优先缺口和匹配度。");
        gapTool.put("strict", true);
        ObjectNode gapParameters = gapTool.putObject("parameters");
        gapParameters.put("type", "object");
        ObjectNode gapProperties = gapParameters.putObject("properties");
        gapProperties.putObject("targetRole").put("type", "string");
        gapProperties.putObject("currentSkills").put("type", "string");
        gapParameters.putArray("required").add("targetRole").add("currentSkills");
        gapParameters.put("additionalProperties", false);

        ObjectNode planTool = toolsNode.addObject();
        planTool.put("type", "function");
        planTool.put("name", "build_learning_plan");
        planTool.put("description", "根据技能缺口、每周时间和周期生成分阶段学习计划。");
        planTool.put("strict", true);
        ObjectNode planParameters = planTool.putObject("parameters");
        planParameters.put("type", "object");
        ObjectNode planProperties = planParameters.putObject("properties");
        ObjectNode gaps = planProperties.putObject("missingSkills");
        gaps.put("type", "array");
        gaps.putObject("items").put("type", "string");
        planProperties.putObject("weeklyHours").put("type", "integer");
        planProperties.putObject("weeks").put("type", "integer");
        planParameters.putArray("required").add("missingSkills").add("weeklyHours").add("weeks");
        planParameters.put("additionalProperties", false);
        return toolsNode;
    }

    private String execute(String name, JsonNode arguments) {
        return switch (name) {
            case "analyze_skill_gap" -> tools.analyzeSkillGap(
                    arguments.path("targetRole").asText(),
                    arguments.path("currentSkills").asText());
            case "build_learning_plan" -> tools.buildLearningPlan(
                    toStringList(arguments.path("missingSkills")),
                    arguments.path("weeklyHours").asInt(10),
                    arguments.path("weeks").asInt(8));
            default -> "{\"error\":\"未知工具\"}";
        };
    }

    private List<String> toStringList(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(item -> values.add(item.asText()));
        return values;
    }

    private String extractText(JsonNode response) {
        StringBuilder text = new StringBuilder();
        for (JsonNode output : response.path("output")) {
            if (!"message".equals(output.path("type").asText())) {
                continue;
            }
            for (JsonNode content : output.path("content")) {
                if ("output_text".equals(content.path("type").asText())) {
                    if (!text.isEmpty()) {
                        text.append("\n");
                    }
                    text.append(content.path("text").asText());
                }
            }
        }
        return text.toString();
    }

    private String description(String name) {
        return "analyze_skill_gap".equals(name)
                ? "分析岗位技能要求与当前技能的差距"
                : "根据技能缺口生成分阶段学习计划";
    }
}
