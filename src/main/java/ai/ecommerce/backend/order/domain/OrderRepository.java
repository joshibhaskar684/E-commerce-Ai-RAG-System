package ai.ecommerce.backend.order.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;
import org.springframework.data.mongodb.repository.Aggregation;

import java.util.List;
import java.util.Optional;

/** Every method for a customer or seller takes their id, so a query cannot return someone else's order. */
public interface OrderRepository extends ReadOnlyRepository<Order, String> {

    List<Order> findTop5ByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    List<Order> findTop10ByItemsSellerIdOrderByCreatedAtDesc(Long sellerId);

    List<Order> findTop10ByItemsSellerIdAndOrderStatusOrderByCreatedAtDesc(Long sellerId, String orderStatus);

    List<Order> findByItemsSellerIdAndOrderStatus(Long sellerId, String orderStatus);

    @Aggregation({"{ $match: { 'items.sellerId': ?0 } }", "{ $group: { _id: '$orderStatus', count: { $sum: 1 } } }"})
    List<StatusCount> countByStatusForSeller(Long sellerId);

    /** For admins only. */
    Optional<Order> findByOrderNumber(String orderNumber);

    /** For admins only. */
    @Aggregation("{ $group: { _id: '$orderStatus', count: { $sum: 1 } } }")
    List<StatusCount> countByStatus();
}
