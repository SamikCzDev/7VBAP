package cz.sportres.filter;

/** The {@code filter} expression cannot be processed (syntax, unknown field, incompatible value). */
public class InvalidFilterException extends RuntimeException {

    public InvalidFilterException(String message) {
        super(message);
    }
}
