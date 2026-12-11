package fyi.bytesofjose.cfdi.pac;

public final class CancelMotivo {

    private static final int ANEXO20_CODE_LENGTH = 2;

    private final String code;

    private CancelMotivo(String code) {
        this.code = code;
    }

    public static PacResult<CancelMotivo> parse(String raw) {
        if (raw == null || !raw.matches("\\d{" + ANEXO20_CODE_LENGTH + "}")) {
            return new PacResult.Err<>(
                    new PacError(
                            PacError.Code.VALIDATION,
                            "cancel motivo must be a "
                                    + ANEXO20_CODE_LENGTH
                                    + "-digit Anexo 20 code"));
        }
        return new PacResult.Ok<>(new CancelMotivo(raw));
    }

    public String code() {
        return code;
    }
}
