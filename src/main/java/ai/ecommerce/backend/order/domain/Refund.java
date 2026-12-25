package ai.ecommerce.backend.order.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

/** A refund ("refunds" collection). Gateway ids are left out on purpose. */
@Document("refunds")
public record Refund(
        @Id String id,
        String orderId,
        String refundNumber,
        BigDecimal refundAmount,
        String refundStatus,
        String refundReason,
        Instant createdAt,
        Instant processedAt
) {
}
