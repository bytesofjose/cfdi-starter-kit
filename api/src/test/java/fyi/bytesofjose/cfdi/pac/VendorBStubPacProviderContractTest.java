package fyi.bytesofjose.cfdi.pac;

import org.junit.jupiter.api.DisplayName;

@DisplayName("Contract satisfied by a second, independent adapter (AC4)")
class VendorBStubPacProviderContractTest extends PacProviderContractTest {

    @Override
    protected PacProvider provider() {
        return new VendorBStubPacProvider();
    }
}
