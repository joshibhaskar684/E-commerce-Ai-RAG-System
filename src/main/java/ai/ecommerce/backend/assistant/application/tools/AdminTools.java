package ai.ecommerce.backend.assistant.application.tools;

import ai.ecommerce.backend.account.application.AccountService;
import ai.ecommerce.backend.account.application.AccountView;
import ai.ecommerce.backend.catalog.application.CatalogService;
import ai.ecommerce.backend.order.application.OrderService;
import ai.ecommerce.backend.order.application.OrderView;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.Map;

/** What an admin can ask about the whole store. */
@RequiredArgsConstructor
class AdminTools {

    private final CurrentUser user;
    private final OrderService orders;
    private final CatalogService catalog;
    private final AccountService accounts;

    @Tool(description = "Store totals: products on sale, orders by status, users by role, sellers and shops by status")
    StoreTotals storeTotals() {
        return new StoreTotals(catalog.countOnSale(user), orders.countByStatus(user), accounts.counts(user));
    }

    @Tool(description = "The sellers and shops that are waiting for approval, oldest first")
    AccountView.PendingApprovals pendingApprovals() {
        return accounts.pendingApprovals(user);
    }

    @Tool(description = "Any customer's order with its items, status history, payments and refunds")
    OrderView.Details anyOrder(@ToolParam(description = "Order number, for example ORD-1A2B3C4D") String orderNumber) {
        return orders.anyOrder(user, orderNumber);
    }

    record StoreTotals(long productsOnSale, Map<String, Long> ordersByStatus, AccountView.Counts accounts) {
    }
}
