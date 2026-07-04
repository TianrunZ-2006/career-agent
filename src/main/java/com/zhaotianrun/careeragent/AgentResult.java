package com.zhaotianrun.careeragent;

import java.util.List;

public record AgentResult(String mode, String answer, List<ToolTrace> traces) {
}
