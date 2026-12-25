package ai.ecommerce.backend.order.application;

import ai.ecommerce.backend.order.domain.CartRepository;
import ai.ecommerce.backend.order.domain.Order;
import ai.ecommerce.backend.order.domain.OrderRepository;
import ai.ecommerce.backend.order.domain.PaymentRepository;
import ai.ecommerce.backend.order.domain.RefundRepository;
import ai.ecommerce.backend.order.domain.StatusCount;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import ai.ecommerce.backend.shared.domain.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Live order data. Each method takes the signed-in user and only returns what that user is allowed to see. */
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final CartRepository carts;

    /* ---- customer ---- */

    public List<OrderView.Summary> recentOrders(CurrentUser user) {
        return orders.findTop5ByUserIdOrderByCreatedAtDesc(user.requireUserId()).stream()
                .map(OrderView.Summary::of)
                .toList();
    }

    /** Someone else's order gives the same "not found" answer as a missing one, so order numbers cannot be probed. */
    public OrderView.Details order(CurrentUser user, String orderNumber) {
        return orders.findByOrderNumberAndUserId(clean(orderNumber), user.requireUserId())
                .map(this::withPayments)
                .orElseThrow(() -> new NotFoundException("There is no order with this number in the customer's account."));
    }

    public OrderView.CartContents cart(CurrentUser user) {
        return carts.findFirstByUserId(user.requireUserId())
                .map(OrderView.CartContents::of)
                .orElseThrow(() -> new NotFoundException("The cart is empty."));
    }

    /* ---- seller ---- */

    public List<OrderView.SellerOrder> sellerOrders(CurrentUser user, String status) {
        Long sellerId = user.requireSellerId();
        List<Order> found = status == null || status.isBlank()
                ? orders.findTop10ByItemsSellerIdOrderByCreatedAtDesc(sellerId)
                : orders.findTop10ByItemsSellerIdAndOrderStatusOrderByCreatedAtDesc(sellerId, clean(status).replace(' ', '_'));
        return found.stream().map(order -> OrderView.SellerOrder.of(order, sellerId)).toList();
    }

    public OrderView.SalesSummary salesSummary(CurrentUser user) {
        Long sellerId = user.requireSellerId();
        BigDecimal revenue = orders.findByItemsSellerIdAndOrderStatus(sellerId, "DELIVERED").stream()
                .flatMap(order -> order.itemsOf(sellerId).stream())
                .map(Order.Item::subtotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderView.SalesSummary(byStatus(orders.countByStatusForSeller(sellerId)), revenue);
    }

    /* ---- admin ---- */

    public OrderView.Details anyOrder(CurrentUser user, String orderNumber) {
        user.requireAdmin();
        return orders.findByOrderNumber(clean(orderNumber))
                .map(this::withPayments)
                .orElseThrow(() -> new NotFoundException("There is no order with this number."));
    }

    public Map<String, Long> countByStatus(CurrentUser user) {
        user.requireAdmin();
        return byStatus(orders.countByStatus());
    }

    private OrderView.Details withPayments(Order order) {
        return OrderView.Details.of(order,
                payments.findByOrderIdOrderByCreatedAtDesc(order.id()),
                refunds.findByOrderIdOrderByCreatedAtDesc(order.id()));
    }

    private static Map<String, Long> byStatus(List<StatusCount> counts) {
        Map<String, Long> result = new TreeMap<>();
        counts.forEach(count -> result.put(String.valueOf(count.status()), count.count()));
        return result;
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
    }
}
