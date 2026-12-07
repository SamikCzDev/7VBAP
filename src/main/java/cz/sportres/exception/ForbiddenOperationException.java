package cz.sportres.exception;

/** Přihlášený uživatel nemá k danému záznamu přístup (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
