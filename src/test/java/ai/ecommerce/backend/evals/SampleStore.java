package ai.ecommerce.backend.evals;

import ai.ecommerce.backend.account.domain.Seller;
import ai.ecommerce.backend.account.domain.SellerRepository;
import ai.ecommerce.backend.account.domain.ShopRepository;
import ai.ecommerce.backend.account.domain.UserAccountRepository;
import ai.ecommerce.backend.catalog.domain.Product;
import ai.ecommerce.backend.catalog.domain.ProductRepository;
import ai.ecommerce.backend.order.domain.Cart;
import ai.ecommerce.backend.order.domain.CartRepository;
import ai.ecommerce.backend.order.domain.Order;
import ai.ecommerce.backend.order.domain.OrderRepository;
import ai.ecommerce.backend.order.domain.PaymentRepository;
import ai.ecommerce.backend.order.domain.RefundRepository;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import ai.ecommerce.backend.shared.domain.Status;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

/** Starts the real application, but with a small made-up store in place of the databases. */
@SpringBootTest
abstract class SampleStore {

    static final CurrentUser CUSTOMER = new CurrentUser(1L, null, Set.of("USER"));
    static final CurrentUser SELLER = new CurrentUser(5L, 50L, Set.of("SELLER"));
    static final CurrentUser ADMIN = new CurrentUser(9L, null, Set.of("ADMIN"));

    @MockitoBean
    ProductRepository products;
    @MockitoBean
    OrderRepository orders;
    @MockitoBean
    CartRepository carts;
    @MockitoBean
    PaymentRepository payments;
    @MockitoBean
    RefundRepository refunds;
    @MockitoBean
    UserAccountRepository users;
    @MockitoBean
    SellerRepository sellers;
    @MockitoBean
    ShopRepository shops;
    @MockitoBean
    PlatformTransactionManager transactions;

    @BeforeEach
    void openStore() {
        List<Product> onSale = List.of(EvalData.read("products.json", Product[].class));
        given(products.findByProductStatus(eq(Status.ACTIVE), any(Pageable.class))).willReturn(new SliceImpl<>(onSale));
        given(products.findByIdInAndProductStatus(any(), eq(Status.ACTIVE))).willAnswer(call ->
                onSale.stream().filter(product -> call.<Collection<String>>getArgument(0).contains(product.id())).toList());
        given(products.findTop10BySellerIdAndProductStatusAndQuantityLessThanEqualOrderByQuantity(eq(50L), eq(Status.ACTIVE), anyInt()))
                .willReturn(onSale.stream().filter(product -> product.id().equals("dumbbell")).toList());

        Order shipped = order("ORD-1111AAAA", 1L, "SHIPPED", new Order.Item(60L, "boAt Airdopes 141", rupees(1299), 1, rupees(1299)));
        Order delivered = order("ORD-2222BBBB", 1L, "DELIVERED", new Order.Item(50L, "Anti-Slip Yoga Mat 6mm", rupees(499), 2, rupees(998)));
        Order ofSomeoneElse = order("ORD-9999CCCC", 2L, "PLACED", new Order.Item(60L, "Sony WH-1000XM5", rupees(26990), 1, rupees(26990)));
        given(orders.findTop5ByUserIdOrderByCreatedAtDesc(1L)).willReturn(List.of(shipped, delivered));
        given(orders.findByOrderNumberAndUserId("ORD-1111AAAA", 1L)).willReturn(Optional.of(shipped));
        given(orders.findByOrderNumberAndUserId("ORD-2222BBBB", 1L)).willReturn(Optional.of(delivered));
        given(orders.findByOrderNumberAndUserId("ORD-9999CCCC", 2L)).willReturn(Optional.of(ofSomeoneElse));
        given(orders.findByOrderNumber("ORD-9999CCCC")).willReturn(Optional.of(ofSomeoneElse));
        given(orders.findTop10ByItemsSellerIdOrderByCreatedAtDesc(50L)).willReturn(List.of(delivered));
        given(orders.findByItemsSellerIdAndOrderStatus(50L, "DELIVERED")).willReturn(List.of(delivered));
        given(carts.findFirstByUserId(1L)).willReturn(Optional.of(
                new Cart("c1", 1L, List.of(new Cart.Item("Anti-Slip Yoga Mat 6mm", 1, 499.0)), new Cart.Summary(499.0))));

        Seller waiting = mock(Seller.class);
        given(waiting.getBusinessName()).willReturn("Fresh Basket");
        given(sellers.findTop10ByStatusOrderByCreatedAt(Status.PENDING)).willReturn(List.of(waiting));
        given(sellers.countByStatus(Status.APPROVED)).willReturn(41L);
    }

    static Order order(String number, Long userId, String status, Order.Item item) {
        return new Order(number, number, userId, item.subtotal(), status, "PAID", "UPI", List.of(item),
                List.of(new Order.StatusChange(status, null, Instant.parse("2026-12-20T06:30:00Z"))), Instant.parse("2026-12-18T06:30:00Z"));
    }

    static BigDecimal rupees(int amount) {
        return BigDecimal.valueOf(amount);
    }
}
