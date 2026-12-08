package cz.sportres.exception;

/** The authenticated user may not access the given record (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
