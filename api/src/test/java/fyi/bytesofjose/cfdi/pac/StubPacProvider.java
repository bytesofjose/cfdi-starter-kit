package fyi.bytesofjose.cfdi.pac;

import fyi.bytesofjose.cfdi.dto.v40.CancelEstado;
import fyi.bytesofjose.cfdi.dto.v40.CancelOutcome;
import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class StubPacProvider implements PacProvider {

    static final String STAMPED_UUID = "00000000-0000-0000-0000-000000000001";

    private final Map<String, VerifyEstado> known = new HashMap<>();

    public StubPacProvider() {
        known.put(STAMPED_UUID, VerifyEstado.TIMBRADO);
    }

    @Override
    public PacResult<Timbre> stamp(SealedCfdi sealedXml) {
        if (sealedXml.xml().contains("reject")) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.DUPLICATE, "el PAC rechazó el CFDI"));
        }
        return new PacResult.Ok<>(
                new Timbre(STAMPED_UUID, "sat-seal", Instant.parse("2026-12-11T00:00:00Z"), "3000"));
    }

    @Override
    public PacResult<VerifyEstado> verify(CfdiUuid uuid) {
        VerifyEstado estado = known.get(uuid.value());
        if (estado == null) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.NOT_FOUND, "uuid de CFDI desconocido"));
        }
        return new PacResult.Ok<>(estado);
    }

    @Override
    public PacResult<CancelOutcome> cancel(CfdiUuid uuid, CancelMotivo motivo) {
        if (!known.containsKey(uuid.value())) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.NOT_FOUND, "uuid de CFDI desconocido"));
        }
        if (motivo.code().equals("99")) {
            return new PacResult.Ok<>(new CancelOutcome(CancelEstado.RECHAZADO, motivo.code()));
        }
        known.put(uuid.value(), VerifyEstado.CANCELADO);
        return new PacResult.Ok<>(new CancelOutcome(CancelEstado.CANCELADO, motivo.code()));
    }
}
