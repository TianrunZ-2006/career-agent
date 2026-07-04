# AI 实习求职规划智能体

一个面向大学生的工具调用型 AI Agent。用户输入目标实习岗位、当前技能和可投入时间后，智能体会调用本地工具分析技能差距、生成分阶段学习计划，并展示完整调用轨迹。

## 项目特点

- 使用 Spring Boot + Thymeleaf 提供可交互网页
- 按 Agent 循环处理模型输出、执行工具并回传结果
- 内置 analyze_skill_gap 和 build_learning_plan 两个工具
- 支持 OpenAI Responses API Function Calling
- 未配置 API Key 时自动进入离线演示模式
- 对表单参数进行校验，在线调用失败时安全回退

## 技术栈

- Java 17
- Spring Boot 3.5
- Spring MVC / Thymeleaf
- Jakarta Validation
- OpenAI Responses API（原生 Java HttpClient）
- Jackson / JUnit 5 / Maven

## Agent 工作流

~~~text
用户目标与技能
      ↓
模型选择工具
      ↓
analyze_skill_gap
      ↓
build_learning_plan
      ↓
模型整合工具结果并生成建议
~~~

离线模式调用同一组本地工具，因此不需要 API Key 也可以体验主要功能和调用轨迹。

## 运行方式

~~~powershell
.\mvnw.cmd spring-boot:run
~~~

打开 <http://localhost:8081>。

### 启用 OpenAI 在线模式

不要把 API Key 写进代码或提交到 Git。请通过环境变量配置：

~~~powershell
$env:OPENAI_API_KEY="你的 API Key"
.\mvnw.cmd spring-boot:run
~~~

可选配置：

~~~powershell
$env:OPENAI_MODEL="gpt-5.4-mini"
$env:OPENAI_BASE_URL="https://api.openai.com/v1"
~~~

## 测试

~~~powershell
.\mvnw.cmd test
~~~

## 参考

- [OpenAI Function Calling](https://developers.openai.com/api/docs/guides/function-calling)
- [OpenAI Models](https://developers.openai.com/api/docs/models)

## 后续计划

- 保存多次分析记录并比较学习进度
- 支持粘贴真实岗位 JD 进行关键词提取
- 为工具调用增加耗时、错误率和简单评估指标
