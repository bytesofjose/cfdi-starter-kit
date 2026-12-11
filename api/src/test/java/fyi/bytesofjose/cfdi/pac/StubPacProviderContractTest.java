package fyi.bytesofjose.cfdi.pac;

import org.junit.jupiter.api.DisplayName;

@DisplayName("Contract satisfied by the in-process stub adapter")
class StubPacProviderContractTest extends PacProviderContractTest {

    @Override
    protected PacProvider provider() {
        return new StubPacProvider();
    }
}
