package ai.ecommerce.backend.assistant.infrastructure;

import ai.ecommerce.backend.shared.domain.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Decides what the model is told when a tool fails. Technical details stay in our log. */
@Slf4j
@Component
public class ToolErrorHandler implements ToolExecutionExceptionProcessor {

    @Override
    public String process(ToolExecutionException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof NotFoundException || cause instanceof AccessDeniedException) {
            return cause.getMessage();
        }
        log.error("The tool {} failed", exception.getToolDefinition().name(), cause);
        return "This information is not available right now. Ask the user to try again later.";
    }
}
