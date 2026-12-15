package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryFolioStore implements FolioStore {

    private final Map<String, Folio> folios = new HashMap<>();

    @Override
    public synchronized PacResult<Folio> save(Folio folio) {
        if (folios.containsKey(folio.uuid().value())) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.DUPLICATE, "el folio ya existe para este UUID"));
        }
        folios.put(folio.uuid().value(), folio);
        return new PacResult.Ok<>(folio);
    }

    @Override
    public synchronized PacResult<Folio> update(Folio folio) {
        if (!folios.containsKey(folio.uuid().value())) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.NOT_FOUND, "el folio no existe para este UUID"));
        }
        folios.put(folio.uuid().value(), folio);
        return new PacResult.Ok<>(folio);
    }

    @Override
    public synchronized Optional<Folio> findByUuid(CfdiUuid uuid) {
        return Optional.ofNullable(folios.get(uuid.value()));
    }

    @Override
    public synchronized int count() {
        return folios.size();
    }
}
