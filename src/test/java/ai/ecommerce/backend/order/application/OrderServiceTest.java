package ai.ecommerce.backend.order.application;

import ai.ecommerce.backend.order.domain.CartRepository;
import ai.ecommerce.backend.order.domain.Order;
import ai.ecommerce.backend.order.domain.OrderRepository;
import ai.ecommerce.backend.order.domain.PaymentRepository;
import ai.ecommerce.backend.order.domain.RefundRepository;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import ai.ecommerce.backend.shared.domain.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/** Authorization: everyone gets only their own data. */
class OrderServiceTest {

    private static final CurrentUser CUSTOMER = new CurrentUser(1L, null, Set.of("USER"));
    private static final CurrentUser SELLER = new CurrentUser(2L, 50L, Set.of("SELLER"));

    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderService service = new OrderService(
            orders, mock(PaymentRepository.class), mock(RefundRepository.class), mock(CartRepository.class));

    /** One order of customer 1 with products of two different sellers. */
    private final Order order = new Order("id1", "ORD-AAAA1111", 1L, new BigDecimal("1500"), "DELIVERED", "PAID", "UPI",
            List.of(new Order.Item(50L, "Yoga Mat", new BigDecimal("500"), 2, new BigDecimal("1000")),
                    new Order.Item(99L, "Lamp", new BigDecimal("500"), 1, new BigDecimal("500"))),
            null, Instant.parse("2026-12-01T10:00:00Z"));

    @Test
    void customerSeesTheirOwnOrder() {
        given(orders.findByOrderNumberAndUserId("ORD-AAAA1111", 1L)).willReturn(Optional.of(order));

        OrderView.Details details = service.order(CUSTOMER, " ord-aaaa1111 ");

        assertThat(details.order().status()).isEqualTo("DELIVERED");
        assertThat(details.order().placedOn()).isEqualTo("1 Dec 2026, 3:30 PM");
    }

    @Test
    void anotherCustomersOrderLooksLikeOneThatDoesNotExist() {
        given(orders.findByOrderNumber("ORD-AAAA1111")).willReturn(Optional.of(order));
        CurrentUser stranger = new CurrentUser(7L, null, Set.of("USER"));

        assertThatThrownBy(() -> service.order(stranger, "ORD-AAAA1111"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("There is no order with this number in the customer's account.");
    }

    @Test
    void sellerSeesOnlyTheirOwnItemsAndRevenue() {
        given(orders.findTop10ByItemsSellerIdOrderByCreatedAtDesc(50L)).willReturn(List.of(order));
        given(orders.findByItemsSellerIdAndOrderStatus(50L, "DELIVERED")).willReturn(List.of(order));

        assertThat(service.sellerOrders(SELLER, null).get(0).items())
                .extracting(OrderView.Line::product).containsExactly("Yoga Mat");
        assertThat(service.salesSummary(SELLER).deliveredRevenue()).isEqualByComparingTo("1000");
    }

    @Test
    void nobodyCanUseTheDataOfAHigherRole() {
        CurrentUser guest = CurrentUser.guest();
        assertThatThrownBy(() -> service.recentOrders(guest)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.order(guest, "ORD-AAAA1111")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.cart(guest)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.sellerOrders(CUSTOMER, null)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.salesSummary(CUSTOMER)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.anyOrder(SELLER, "ORD-AAAA1111")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.countByStatus(SELLER)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(orders);
    }
}
