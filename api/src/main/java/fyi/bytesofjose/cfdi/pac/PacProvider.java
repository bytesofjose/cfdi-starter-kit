package fyi.bytesofjose.cfdi.pac;

import fyi.bytesofjose.cfdi.dto.v40.CancelOutcome;
import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;

public interface PacProvider {

    PacResult<Timbre> stamp(SealedCfdi sealedXml);

    PacResult<VerifyEstado> verify(CfdiUuid uuid);

    PacResult<CancelOutcome> cancel(CfdiUuid uuid, CancelMotivo motivo);
}
