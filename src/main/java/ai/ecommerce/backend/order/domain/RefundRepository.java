package ai.ecommerce.backend.order.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;

import java.util.List;

public interface RefundRepository extends ReadOnlyRepository<Refund, String> {

    List<Refund> findByOrderIdOrderByCreatedAtDesc(String orderId);
}
