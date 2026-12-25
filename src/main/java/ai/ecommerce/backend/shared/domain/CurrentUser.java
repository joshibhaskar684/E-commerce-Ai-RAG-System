package ai.ecommerce.backend.shared.domain;

import org.springframework.security.access.AccessDeniedException;

import java.util.Set;

/**
 * Who is asking. It is built only from the verified login token, never from the chat text or the request body,
 * so neither the user nor the model can pretend to be someone else.
 */
public record CurrentUser(Long userId, Long sellerId, Set<String> roles) {

    public static CurrentUser guest() {
        return new CurrentUser(null, null, Set.of());
    }

    public boolean isSignedIn() {
        return userId != null;
    }

    /** Only the seller login puts a seller id in the token. It is open to sellers and to admins who own a shop. */
    public boolean isSeller() {
        return sellerId != null && (roles.contains("SELLER") || isAdmin());
    }

    public boolean isAdmin() {
        return roles.contains("ADMIN");
    }

    public Long requireUserId() {
        if (!isSignedIn()) {
            throw new AccessDeniedException("Please sign in to see this.");
        }
        return userId;
    }

    public Long requireSellerId() {
        if (!isSeller()) {
            throw new AccessDeniedException("Please sign in with a seller account to see this.");
        }
        return sellerId;
    }

    public void requireAdmin() {
        if (!isAdmin()) {
            throw new AccessDeniedException("Only an admin can see this.");
        }
    }
}
