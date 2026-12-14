package fyi.bytesofjose.cfdi.stamp;

import java.util.Set;

public class InMemoryReceptorCatalog implements ReceptorCatalog {

    private final Set<Rfc> known;

    public InMemoryReceptorCatalog(Set<Rfc> known) {
        this.known = Set.copyOf(known);
    }

    @Override
    public boolean isKnown(Rfc receptorRfc) {
        return known.contains(receptorRfc);
    }
}
