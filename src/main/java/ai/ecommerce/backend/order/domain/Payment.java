package ai.ecommerce.backend.order.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

/** A payment attempt ("payments" collection). Gateway ids and signatures are left out on purpose. */
@Document("payments")
public record Payment(
        @Id String id,
        String orderId,
        String paymentNumber,
        BigDecimal totalAmount,
        String paymentMethod,
        String paymentStatus,
        String failureReason,
        Instant createdAt
) {
}
