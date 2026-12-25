package ai.ecommerce.backend.account.domain;

import ai.ecommerce.backend.shared.domain.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/** A seller application (MySQL). PAN, GST, bank account and address are left out on purpose. */
@Entity
@Immutable
@Getter
@Table(name = "seller")
public class Seller {

    @Id
    private Long id;
    private Long userId;
    @Column(name = "business_owner_name")
    private String businessName;
    /** Stored as a number, see {@link Status}. */
    private Status status;
    @Lob
    private String rejectionReason;
    private LocalDateTime createdAt;
}
