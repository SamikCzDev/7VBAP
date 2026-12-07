package cz.sportres.exception;

public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Neplatný e-mail nebo heslo");
    }
}
