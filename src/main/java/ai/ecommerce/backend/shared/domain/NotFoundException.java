package ai.ecommerce.backend.shared.domain;

/** Something the user asked about does not exist, or is not theirs. The message is safe to show to the user. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
