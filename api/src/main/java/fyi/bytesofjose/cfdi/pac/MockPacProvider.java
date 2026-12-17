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

    private final MockPacConfig config;
    private final Map<String, Timbre> stampedByXml = new HashMap<>();
    private final Map<String, VerifyEstado> estadoByUuid = new HashMap<>();

    public MockPacProvider() {
        this(MockPacConfig.defaults());
    }

    public MockPacProvider(MockPacConfig config) {
        this.config = config;
    }

    @Override
    public synchronized PacResult<Timbre> stamp(SealedCfdi sealedXml) {
        if (config.timeoutFailure()) {
            try {
                Thread.sleep(config.simulatedLatency().toMillis());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return new PacResult.Err<>(
                    new PacError(PacError.Code.TIMEOUT, "el PAC no respondió a tiempo"));
        }
        if (config.expiredCsdFailure()) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.VALIDATION, "el certificado CSD está vencido"));
        }
        if (config.duplicateFailure()) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.DUPLICATE, "el CFDI ya fue timbrado"));
        }
        Timbre existing = stampedByXml.get(sealedXml.xml());
        if (existing != null) {
            return new PacResult.Ok<>(existing);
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
