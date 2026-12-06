package com.example.agent;

import java.util.Map;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.FunctionTool;

/**
 * A first agent: a model, an instruction, and one Java method it may call.
 *
 * The tool here returns fixed numbers so the example runs without any setup.
 * The log-triage project (08) replaces it with a real Cloud Logging query.
 */
public class LogTriageAgent {

    /** The dev web UI and the CLI runner look for this field. */
    public static final BaseAgent ROOT_AGENT = initAgent();

    private static BaseAgent initAgent() {
        return LlmAgent.builder()
                .name("log_triage_agent")
                .description("Answers questions about recent errors in a service")
                .instruction("""
                        You help engineers look into production errors.
                        Always call the countErrors tool before you answer a question
                        about errors. Say which service and time window you used.
                        If the user does not name a service, ask for it.
                        """)
                .model(modelName())
                .tools(FunctionTool.create(LogTriageAgent.class, "countErrors"))
                .build();
    }

    /** The model can be changed without touching the code: export GEMINI_MODEL=... */
    private static String modelName() {
        String fromEnv = System.getenv("GEMINI_MODEL");
        return (fromEnv == null || fromEnv.isBlank()) ? "gemini-flash-latest" : fromEnv;
    }

    @Schema(description = "Counts ERROR log entries for one service in the last N minutes")
    public static Map<String, Object> countErrors(
            @Schema(name = "service", description = "The service name, for example checkout")
            String service,
            @Schema(name = "minutes", description = "How many minutes to look back, from 1 to 120")
            int minutes) {

        // Check what the model asked for. Never trust tool arguments blindly.
        if (minutes < 1 || minutes > 120) {
            return Map.of("status", "error", "message", "minutes must be between 1 and 120");
        }

        // Fixed numbers for the first article.
        int errors = switch (service == null ? "" : service.toLowerCase()) {
            case "checkout" -> 42;
            case "inventory" -> 3;
            default -> 0;
        };

        return Map.of(
                "status", "ok",
                "service", String.valueOf(service),
                "minutes", minutes,
                "errors", errors);
    }
}
