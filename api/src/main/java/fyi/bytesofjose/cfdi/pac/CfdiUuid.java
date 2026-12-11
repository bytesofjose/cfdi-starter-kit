package fyi.bytesofjose.cfdi.pac;

import java.util.UUID;

public final class CfdiUuid {

    private final String value;

    private CfdiUuid(String value) {
        this.value = value;
    }

    public static PacResult<CfdiUuid> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.VALIDATION, "CFDI uuid must not be blank"));
        }
        try {
            UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.VALIDATION, "CFDI uuid is not a valid UUID"));
        }
        return new PacResult.Ok<>(new CfdiUuid(raw));
    }

    public String value() {
        return value;
    }
}
