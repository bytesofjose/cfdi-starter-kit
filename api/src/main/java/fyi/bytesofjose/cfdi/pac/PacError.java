package fyi.bytesofjose.cfdi.pac;

public record PacError(Code code, String message) {

    public enum Code {
        VALIDATION,
        AUTH,
        DUPLICATE,
        TIMEOUT,
        NOT_FOUND
    }
}
