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
                            "el motivo de cancelación debe ser un código Anexo 20 de "
                                    + ANEXO20_CODE_LENGTH
                                    + " dígitos"));
        }
        return new PacResult.Ok<>(new CancelMotivo(raw));
    }

    public String code() {
        return code;
    }
}
