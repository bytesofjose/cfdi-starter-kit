package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import java.math.BigDecimal;
import java.time.Instant;

public record Folio(
        CfdiUuid uuid,
        Rfc emisorRfc,
        Rfc receptorRfc,
        BigDecimal total,
        FolioEstado estado,
        String xml,
        Instant creadoEn,
        String motivoCancelacion,
        String motivoRechazo) {
}
