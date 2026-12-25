package ai.ecommerce.backend.order.domain;

import org.springframework.data.annotation.Id;

public record StatusCount(@Id String status, long count) {
}
