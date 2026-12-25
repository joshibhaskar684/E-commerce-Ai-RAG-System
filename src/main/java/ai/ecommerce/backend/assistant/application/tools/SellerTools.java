package ai.ecommerce.backend.assistant.application.tools;

import ai.ecommerce.backend.account.application.AccountService;
import ai.ecommerce.backend.account.application.AccountView;
import ai.ecommerce.backend.catalog.application.CatalogService;
import ai.ecommerce.backend.catalog.application.StockView;
import ai.ecommerce.backend.order.application.OrderService;
import ai.ecommerce.backend.order.application.OrderView;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;

/** What a seller can ask about their own business. */
@RequiredArgsConstructor
class SellerTools {

    private final CurrentUser user;
    private final OrderService orders;
    private final CatalogService catalog;
    private final AccountService accounts;

    @Tool(description = "The latest orders that customers placed in the user's own shops")
    List<OrderView.SellerOrder> customerOrders(
            @ToolParam(required = false, description = "Only orders with this status: PLACED, CONFIRMED, PROCESSING, PACKED, "
                    + "SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED or RETURN_REQUESTED. Leave empty for all.") String status) {
        return orders.sellerOrders(user, status);
    }

    @Tool(description = "The user's own sales: number of orders by status and the money earned from delivered orders")
    OrderView.SalesSummary mySales() {
        return orders.salesSummary(user);
    }

    @Tool(description = "The user's own products that are out of stock or have only a few units left")
    List<StockView> myLowStock() {
        return catalog.lowStock(user);
    }

    @Tool(description = "The user's own shops with their status, rating and the reason if one was rejected")
    List<AccountView.ShopInfo> myShops() {
        return accounts.shopsOf(user);
    }
}
