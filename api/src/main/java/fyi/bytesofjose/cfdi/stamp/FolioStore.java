package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacResult;
import java.util.Optional;

public interface FolioStore {

    PacResult<Folio> save(Folio folio);

    PacResult<Folio> update(Folio folio);

    Optional<Folio> findByUuid(CfdiUuid uuid);

    int count();
}
