package fyi.bytesofjose.cfdi.pac;

import org.junit.jupiter.api.DisplayName;

@DisplayName("Contrato satisfecho por un segundo adaptador independiente (AC4)")
class VendorBStubPacProviderContractTest extends PacProviderContractTest {

    @Override
    protected PacProvider provider() {
        return new VendorBStubPacProvider();
    }
}
