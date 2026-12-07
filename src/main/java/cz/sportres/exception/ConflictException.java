package cz.sportres.exception;

/** Požadavek je platný, ale koliduje s aktuálním stavem dat (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
