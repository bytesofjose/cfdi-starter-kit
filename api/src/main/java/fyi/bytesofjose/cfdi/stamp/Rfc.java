package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import java.util.Locale;

public final class Rfc {

    private static final String PATTERN = "^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$";

    private final String value;

    private Rfc(String value) {
        this.value = value;
    }

    public static PacResult<Rfc> parse(String raw) {
        if (raw == null) {
            return invalid();
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches(PATTERN)) {
            return invalid();
        }
        return new PacResult.Ok<>(new Rfc(normalized));
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Rfc rfc && value.equals(rfc.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    private static PacResult<Rfc> invalid() {
        return new PacResult.Err<>(
                new PacError(PacError.Code.VALIDATION, "el RFC no tiene formato válido"));
    }
}
