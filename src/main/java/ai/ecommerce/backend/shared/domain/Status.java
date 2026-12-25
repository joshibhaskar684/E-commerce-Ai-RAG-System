package ai.ecommerce.backend.shared.domain;

/**
 * Status of a seller, shop or product. Same values in the same order as Status in the ecommerce base-domains project:
 * the seller table stores the position (0, 1, 2...) and not the name, so the order here must not change.
 */
public enum Status {
    ACTIVE,
    SUCCESS,
    FAILED,
    CANCELLED,
    INACTIVE,
    PENDING,
    APPROVED,
    REJECTED,
    SUSPENDED,
    OUT_OF_STOCK,
    DRAFT,
    DELETED
}
