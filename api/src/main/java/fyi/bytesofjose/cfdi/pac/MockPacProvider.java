package fyi.bytesofjose.cfdi.pac;

import fyi.bytesofjose.cfdi.dto.v40.CancelEstado;
import fyi.bytesofjose.cfdi.dto.v40.CancelOutcome;
import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MockPacProvider implements PacProvider {

    private final Map<String, Timbre> stampedByXml = new HashMap<>();
    private final Map<String, VerifyEstado> estadoByUuid = new HashMap<>();

    @Override
    public synchronized PacResult<Timbre> stamp(SealedCfdi sealedXml) {
        if (stampedByXml.containsKey(sealedXml.xml())) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.DUPLICATE, "el CFDI ya fue timbrado"));
        }
        String uuid = UUID.nameUUIDFromBytes(sealedXml.xml().getBytes(StandardCharsets.UTF_8)).toString();
        Timbre timbre = new Timbre(uuid, "sat-seal-mock", Instant.now(), "3000");
        stampedByXml.put(sealedXml.xml(), timbre);
        estadoByUuid.put(uuid, VerifyEstado.TIMBRADO);
        return new PacResult.Ok<>(timbre);
    }

    @Override
    public synchronized PacResult<VerifyEstado> verify(CfdiUuid uuid) {
        VerifyEstado estado = estadoByUuid.get(uuid.value());
        if (estado == null) {
            return notFound();
        }
        return new PacResult.Ok<>(estado);
    }

    @Override
    public synchronized PacResult<CancelOutcome> cancel(CfdiUuid uuid, CancelMotivo motivo) {
        if (!estadoByUuid.containsKey(uuid.value())) {
            return notFound();
        }
        if (motivo.code().equals("99")) {
            return new PacResult.Ok<>(new CancelOutcome(CancelEstado.RECHAZADO, motivo.code()));
        }
        estadoByUuid.put(uuid.value(), VerifyEstado.CANCELADO);
        return new PacResult.Ok<>(new CancelOutcome(CancelEstado.CANCELADO, motivo.code()));
    }

    private <T> PacResult<T> notFound() {
        return new PacResult.Err<>(
                new PacError(PacError.Code.NOT_FOUND, "uuid de CFDI desconocido"));
    }
}
