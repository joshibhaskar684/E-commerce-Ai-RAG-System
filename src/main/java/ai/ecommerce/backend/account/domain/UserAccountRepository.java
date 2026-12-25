package ai.ecommerce.backend.account.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;

public interface UserAccountRepository extends ReadOnlyRepository<UserAccount, Long> {

    long countByRole(String role);
}
