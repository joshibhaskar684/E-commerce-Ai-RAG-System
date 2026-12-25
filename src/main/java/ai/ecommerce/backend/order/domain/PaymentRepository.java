package ai.ecommerce.backend.order.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;

import java.util.List;

public interface PaymentRepository extends ReadOnlyRepository<Payment, String> {

    List<Payment> findByOrderIdOrderByCreatedAtDesc(String orderId);
}
