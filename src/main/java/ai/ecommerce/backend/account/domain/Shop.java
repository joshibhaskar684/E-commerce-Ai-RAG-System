package ai.ecommerce.backend.account.domain;

import ai.ecommerce.backend.shared.domain.Status;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/** A shop (MySQL). */
@Entity
@Immutable
@Getter
@Table(name = "shop")
public class Shop {

    @Id
    private Long id;
    private Long sellerId;
    private String shopName;
    private String city;
    @Enumerated(EnumType.STRING)
    private Status status;
    @Lob
    private String rejectionReason;
    private Double rating;
    private Integer totalReviews;
    private LocalDateTime createdAt;
}
