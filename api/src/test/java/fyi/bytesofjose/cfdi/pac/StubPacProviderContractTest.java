package fyi.bytesofjose.cfdi.pac;

import org.junit.jupiter.api.DisplayName;

@DisplayName("Contrato satisfecho por el stub adaptador en memoria")
class StubPacProviderContractTest extends PacProviderContractTest {

    @Override
    protected PacProvider provider() {
        return new StubPacProvider();
    }
}
