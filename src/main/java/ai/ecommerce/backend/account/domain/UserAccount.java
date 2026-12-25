package ai.ecommerce.backend.account.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

/**
 * A user from the Auth Service database (MySQL). Only the role is mapped:
 * password, OTP, email and mobile number are left out on purpose, so they can never reach the model.
 */
@Entity
@Immutable
@Getter
@Table(name = "user_details_entity")
public class UserAccount {

    @Id
    private Long id;
    private String role;
}
