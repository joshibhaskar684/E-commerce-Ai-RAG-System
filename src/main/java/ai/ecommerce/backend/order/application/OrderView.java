package ai.ecommerce.backend.order.application;

import ai.ecommerce.backend.order.domain.Cart;
import ai.ecommerce.backend.order.domain.Order;
import ai.ecommerce.backend.order.domain.Payment;
import ai.ecommerce.backend.order.domain.Refund;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The only order data the model ever sees. Amounts are in rupees and dates are in Indian time. */
public final class OrderView {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private OrderView() {
    }

    public record Summary(String orderNumber, String placedOn, String status, String paymentStatus,
                          BigDecimal amount, List<String> products) {

        static Summary of(Order order) {
            return new Summary(order.orderNumber(), date(order.createdAt()), order.orderStatus(), order.paymentStatus(),
                    order.finalAmount(), order.items().stream().map(Order.Item::productName).toList());
        }
    }

    public record Details(Summary order, List<Line> items, List<Step> history,
                          List<PaymentLine> payments, List<RefundLine> refunds) {

        static Details of(Order order, List<Payment> payments, List<Refund> refunds) {
            return new Details(Summary.of(order),
                    order.items().stream().map(Line::of).toList(),
                    order.statusHistory().stream().map(Step::of).toList(),
                    payments.stream().map(PaymentLine::of).toList(),
                    refunds.stream().map(RefundLine::of).toList());
        }
    }

    /** One of a seller's orders: only the seller's own items, and nothing about the customer. */
    public record SellerOrder(String orderNumber, String placedOn, String status, List<Line> items) {

        static SellerOrder of(Order order, Long sellerId) {
            return new SellerOrder(order.orderNumber(), date(order.createdAt()), order.orderStatus(),
                    order.itemsOf(sellerId).stream().map(Line::of).toList());
        }
    }

    public record SalesSummary(Map<String, Long> ordersByStatus, BigDecimal deliveredRevenue) {
    }

    public record CartContents(List<String> items, String total) {

        static CartContents of(Cart cart) {
            return new CartContents(
                    cart.items().stream()
                            .map(item -> item.quantity() + " x " + item.productName() + " at " + rupees(item.price()))
                            .toList(),
                    cart.summary() == null ? null : rupees(cart.summary().totalAmount()));
        }

        /** The Cart Service saves ₹499 as 499.0 */
        private static String rupees(Double amount) {
            return amount == null ? "-" : "₹" + BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
        }
    }

    public record Line(String product, Integer quantity, BigDecimal price) {

        static Line of(Order.Item item) {
            return new Line(item.productName(), item.quantity(), item.price());
        }
    }

    public record Step(String status, String on, String remarks) {

        static Step of(Order.StatusChange change) {
            return new Step(change.newStatus(), date(change.changedAt()), change.remarks());
        }
    }

    public record PaymentLine(String paymentNumber, String status, String method, BigDecimal amount,
                              String failureReason, String on) {

        static PaymentLine of(Payment payment) {
            return new PaymentLine(payment.paymentNumber(), payment.paymentStatus(), payment.paymentMethod(),
                    payment.totalAmount(), payment.failureReason(), date(payment.createdAt()));
        }
    }

    public record RefundLine(String refundNumber, String status, BigDecimal amount, String reason,
                             String requestedOn, String processedOn) {

        static RefundLine of(Refund refund) {
            return new RefundLine(refund.refundNumber(), refund.refundStatus(), refund.refundAmount(),
                    refund.refundReason(), date(refund.createdAt()), date(refund.processedAt()));
        }
    }

    private static String date(Instant instant) {
        return instant == null ? null : DATE.format(instant);
    }
}
