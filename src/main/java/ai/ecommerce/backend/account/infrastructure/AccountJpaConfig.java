package ai.ecommerce.backend.account.infrastructure;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** Users, sellers and shops live in the MySQL database of the Auth Service (spring.datasource). */
@Configuration
@EnableJpaRepositories(basePackages = "ai.ecommerce.backend.account")
public class AccountJpaConfig {
}
