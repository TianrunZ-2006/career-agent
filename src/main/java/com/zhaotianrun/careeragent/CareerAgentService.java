package com.zhaotianrun.careeragent;

import org.springframework.stereotype.Service;

@Service
public class CareerAgentService {

    private final OpenAiCareerAgentClient openAiClient;
    private final OfflineCareerAgent offlineAgent;

    public CareerAgentService(OpenAiCareerAgentClient openAiClient, OfflineCareerAgent offlineAgent) {
        this.openAiClient = openAiClient;
        this.offlineAgent = offlineAgent;
    }

    public AgentResult run(CareerRequest request) {
        if (!openAiClient.isConfigured()) {
            return offlineAgent.run(request, "离线智能体演示（未配置 OPENAI_API_KEY）");
        }
        try {
            return openAiClient.run(request);
        } catch (Exception exception) {
            return offlineAgent.run(request, "离线回退（在线模型暂不可用）");
        }
    }
}

