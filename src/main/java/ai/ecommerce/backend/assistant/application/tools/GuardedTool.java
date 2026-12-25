package ai.ecommerce.backend.assistant.application.tools;

import ai.ecommerce.backend.guardrail.application.InputGuardrail;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Checks what a tool found before the model reads it: product names, shop names, remarks and reasons are written by strangers. */
record GuardedTool(ToolCallback tool, InputGuardrail guardrail) implements ToolCallback {

    /** One text in the JSON result: "..." */
    private static final Pattern TEXT = Pattern.compile("\"([^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+)\"");

    @Override
    public ToolDefinition getToolDefinition() {
        return tool.getToolDefinition();
    }

    @Override
    public String call(String input) {
        return TEXT.matcher(tool.call(input))
                .replaceAll(text -> Matcher.quoteReplacement('"' + check(text.group(1)) + '"'));
    }

    private String check(String text) {
        return guardrail.cleanData(text.replaceAll("\\\\[nrt]", " ")); // JSON writes a line break as \n
    }
}
