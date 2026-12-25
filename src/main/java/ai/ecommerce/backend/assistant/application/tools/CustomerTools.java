package ai.ecommerce.backend.assistant.application.tools;

import ai.ecommerce.backend.account.application.AccountService;
import ai.ecommerce.backend.account.application.AccountView;
import ai.ecommerce.backend.order.application.OrderService;
import ai.ecommerce.backend.order.application.OrderView;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;

/** What a signed-in customer can ask about their own account. The model cannot choose the user: it is fixed here. */
@RequiredArgsConstructor
class CustomerTools {

    private final CurrentUser user;
    private final OrderService orders;
    private final AccountService accounts;

    @Tool(description = "The user's own latest orders: order number, date, status, payment status, amount and products")
    List<OrderView.Summary> myRecentOrders() {
        return orders.recentOrders(user);
    }

    @Tool(description = "One of the user's own orders with its items, status history, payments and refunds")
    OrderView.Details myOrder(@ToolParam(description = "Order number, for example ORD-1A2B3C4D") String orderNumber) {
        return orders.order(user, orderNumber);
    }

    @Tool(description = "The products in the user's own cart and the total")
    OrderView.CartContents myCart() {
        return orders.cart(user);
    }

    @Tool(description = "The status of the user's own application to become a seller, and why it was rejected")
    AccountView.SellerApplication mySellerApplication() {
        return accounts.sellerApplication(user);
    }
}
