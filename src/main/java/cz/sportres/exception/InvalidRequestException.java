package cz.sportres.exception;

/** Hodnota pole porušuje pravidlo, které nelze ověřit anotací na DTO (HTTP 400). */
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
