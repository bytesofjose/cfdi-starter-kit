package fyi.bytesofjose.cfdi.pac;

public final class SealedCfdi {

    private final String xml;

    private SealedCfdi(String xml) {
        this.xml = xml;
    }

    public static PacResult<SealedCfdi> parse(String raw) {
        if (raw == null || raw.isBlank() || !raw.contains("<")) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.VALIDATION, "el CFDI sellado debe ser XML no vacío"));
        }
        return new PacResult.Ok<>(new SealedCfdi(raw));
    }

    public String xml() {
        return xml;
    }
}
