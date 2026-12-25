package ai.ecommerce.backend.assistant.application.tools;

import ai.ecommerce.backend.account.application.AccountService;
import ai.ecommerce.backend.catalog.application.CatalogService;
import ai.ecommerce.backend.guardrail.application.InputGuardrail;
import ai.ecommerce.backend.order.application.OrderService;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Authorization, step 1: the model only gets the tools that fit the user's role, and a guest gets none.
 * Step 2 is in the services: they check the user again and only read that user's data.
 */
@Component
@RequiredArgsConstructor
public class AssistantTools {

    private final OrderService orders;
    private final CatalogService catalog;
    private final AccountService accounts;
    private final InputGuardrail guardrail;

    public List<ToolCallback> availableTo(CurrentUser user) {
        List<Object> tools = new ArrayList<>();
        if (user.isSignedIn()) {
            tools.add(new CustomerTools(user, orders, accounts));
        }
        if (user.isSeller()) {
            tools.add(new SellerTools(user, orders, catalog, accounts));
        }
        if (user.isAdmin()) {
            tools.add(new AdminTools(user, orders, catalog, accounts));
        }
        return Arrays.stream(ToolCallbacks.from(tools.toArray()))
                .<ToolCallback>map(tool -> new GuardedTool(tool, guardrail))
                .toList();
    }
}
