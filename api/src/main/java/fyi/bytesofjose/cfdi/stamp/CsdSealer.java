package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.pac.SealedCfdi;
import java.time.Instant;

public interface CsdSealer {

    PacResult<SealedCfdi> seal(String xml, CsdCertificate csd, Instant now);
}
