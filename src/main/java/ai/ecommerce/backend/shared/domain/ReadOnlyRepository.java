package ai.ecommerce.backend.shared.domain;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

/**
 * Base for every repository in this service. It has no save or delete method,
 * so the assistant can read the ecommerce databases but has no way to change them.
 */
@NoRepositoryBean
public interface ReadOnlyRepository<T, ID> extends Repository<T, ID> {
}
