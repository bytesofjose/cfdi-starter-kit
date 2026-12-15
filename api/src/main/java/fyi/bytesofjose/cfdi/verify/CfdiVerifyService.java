package fyi.bytesofjose.cfdi.verify;

import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacProvider;
import fyi.bytesofjose.cfdi.pac.PacResult;

public class CfdiVerifyService {

    private final PacProvider pac;

    public CfdiVerifyService(PacProvider pac) {
        this.pac = pac;
    }

    public PacResult<VerifyEstado> verify(String rawUuid) {
        PacResult<CfdiUuid> uuidResult = CfdiUuid.parse(rawUuid);
        if (uuidResult instanceof PacResult.Err<CfdiUuid> err) {
            return new PacResult.Err<>(err.error());
        }
        CfdiUuid uuid = ((PacResult.Ok<CfdiUuid>) uuidResult).value();
        return pac.verify(uuid);
    }
}
