package fyi.bytesofjose.cfdi.cancel;

import fyi.bytesofjose.cfdi.dto.v40.CancelEstado;
import fyi.bytesofjose.cfdi.dto.v40.CancelOutcome;
import fyi.bytesofjose.cfdi.pac.CancelMotivo;
import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacProvider;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.stamp.Folio;
import fyi.bytesofjose.cfdi.stamp.FolioEstado;
import fyi.bytesofjose.cfdi.stamp.FolioStore;
import java.util.Optional;

public class CfdiCancelService {

    private final PacProvider pac;
    private final FolioStore folioStore;

    public CfdiCancelService(PacProvider pac, FolioStore folioStore) {
        this.pac = pac;
        this.folioStore = folioStore;
    }

    public PacResult<Folio> cancel(String rawUuid, String rawMotivo) {
        PacResult<CfdiUuid> uuidResult = CfdiUuid.parse(rawUuid);
        if (uuidResult instanceof PacResult.Err<CfdiUuid> err) {
            return new PacResult.Err<>(err.error());
        }
        CfdiUuid uuid = ((PacResult.Ok<CfdiUuid>) uuidResult).value();

        PacResult<CancelMotivo> motivoResult = CancelMotivo.parse(rawMotivo);
        if (motivoResult instanceof PacResult.Err<CancelMotivo> err) {
            return new PacResult.Err<>(err.error());
        }
        CancelMotivo motivo = ((PacResult.Ok<CancelMotivo>) motivoResult).value();

        Optional<Folio> found = folioStore.findByUuid(uuid);
        if (found.isEmpty()) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.NOT_FOUND, "folio no encontrado para este UUID"));
        }
        Folio folio = found.get();
        if (folio.estado() == FolioEstado.CANCELADO) {
            return new PacResult.Ok<>(folio);
        }

        PacResult<CancelOutcome> outcomeResult = pac.cancel(uuid, motivo);
        if (outcomeResult instanceof PacResult.Err<CancelOutcome> err) {
            return new PacResult.Err<>(err.error());
        }
        CancelOutcome outcome = ((PacResult.Ok<CancelOutcome>) outcomeResult).value();

        Folio updated;
        if (outcome.estado() == CancelEstado.CANCELADO) {
            updated = new Folio(
                    folio.uuid(),
                    folio.emisorRfc(),
                    folio.receptorRfc(),
                    folio.total(),
                    FolioEstado.CANCELADO,
                    folio.xml(),
                    folio.creadoEn(),
                    motivo.code(),
                    folio.motivoRechazo());
        } else {
            updated = new Folio(
                    folio.uuid(),
                    folio.emisorRfc(),
                    folio.receptorRfc(),
                    folio.total(),
                    FolioEstado.TIMBRADO,
                    folio.xml(),
                    folio.creadoEn(),
                    folio.motivoCancelacion(),
                    motivo.code());
        }
        return folioStore.update(updated);
    }
}
