package com.zhaotianrun.careeragent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CareerToolsTests {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CareerTools tools = new CareerTools(objectMapper);

    @Test
    void analyzesKnownSkillsAndReturnsGaps() throws Exception {
        JsonNode result = objectMapper.readTree(
                tools.analyzeSkillGap("Java 开发实习生", "Java、Spring Boot、MySQL、GitHub"));

        assertThat(result.path("matchedSkills").size()).isGreaterThan(0);
        assertThat(result.path("priorityGaps").toString()).contains("单元测试");
    }

    @Test
    void createsAPlanWithDeliverables() throws Exception {
        JsonNode result = objectMapper.readTree(
                tools.buildLearningPlan(List.of("REST API", "单元测试"), 10, 8));

        assertThat(result.path("phases").size()).isGreaterThanOrEqualTo(2);
        assertThat(result.path("phases").get(0).path("deliverable").asText()).isNotBlank();
        assertThat(result.path("phases").toString()).contains("项目实战");
    }
}
