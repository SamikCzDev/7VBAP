package cz.sportres.exception;

/** A field value breaks a rule that cannot be checked by an annotation on the DTO (HTTP 400). */
public class InvalidRequestException extends RuntimeException {

    private final String field;

    public InvalidRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
