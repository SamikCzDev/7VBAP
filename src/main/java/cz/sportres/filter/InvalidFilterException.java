package cz.sportres.filter;

/** Výraz v parametru {@code filter} nelze zpracovat (syntaxe, neznámé pole, nekompatibilní hodnota). */
public class InvalidFilterException extends RuntimeException {

    public InvalidFilterException(String message) {
        super(message);
    }
}
