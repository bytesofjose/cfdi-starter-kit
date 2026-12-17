package fyi.bytesofjose.cfdi.pac;

import static org.assertj.core.api.Assertions.assertThat;

import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import fyi.bytesofjose.cfdi.stamp.CfdiRequest;
import fyi.bytesofjose.cfdi.stamp.CfdiStampService;
import fyi.bytesofjose.cfdi.stamp.CsdCertificate;
import fyi.bytesofjose.cfdi.stamp.Folio;
import fyi.bytesofjose.cfdi.stamp.InMemoryFolioStore;
import fyi.bytesofjose.cfdi.stamp.InMemoryReceptorCatalog;
import fyi.bytesofjose.cfdi.stamp.MockCsdSealer;
import fyi.bytesofjose.cfdi.stamp.Rfc;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MockPacProviderTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");
    private static final String EMISOR_RFC = "AAA010101AAA";
    private static final String RECEPTOR_RFC = "BBB020202BBB";
    private static final Duration LATENCY = Duration.ofMillis(100);
    private static final String XML = "<cfdi:Comprobante></cfdi:Comprobante>";

    @Test
    @DisplayName("AC1: mismo XML dos veces en la misma instancia devuelve el mismo Timbre")
    void sameXmlTwiceReturnsIdenticalTimbre() {
        MockPacProvider pac = new MockPacProvider();
        SealedCfdi xml = SealedCfdi.parse(XML).orElseThrow();

        PacResult<Timbre> first = pac.stamp(xml);
        PacResult<Timbre> second = pac.stamp(xml);

        assertThat(first).isInstanceOf(PacResult.Ok.class);
        assertThat(second).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<Timbre>) second).value())
                .isEqualTo(((PacResult.Ok<Timbre>) first).value());
    }

    @Test
    @DisplayName("AC1: dos instancias nuevas derivan el mismo UUID del mismo XML")
    void freshProvidersDeriveIdenticalUuid() {
        SealedCfdi xml = SealedCfdi.parse(XML).orElseThrow();

        Timbre first = new MockPacProvider().stamp(xml).orElseThrow();
        Timbre second = new MockPacProvider().stamp(xml).orElseThrow();

        assertThat(second.uuid()).isEqualTo(first.uuid());
    }

    @Test
    @DisplayName("AC2: bandera duplicateFailure devuelve error DUPLICATE")
    void duplicateFlagReturnsDuplicateError() {
        MockPacProvider pac = new MockPacProvider(
                new MockPacConfig(true, false, false, LATENCY));

        PacResult<Timbre> result = pac.stamp(SealedCfdi.parse(XML).orElseThrow());

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Timbre>) result).error().code())
                .isEqualTo(PacError.Code.DUPLICATE);
    }

    @Test
    @DisplayName("Bandera expiredCsdFailure devuelve VALIDATION por CSD vencido")
    void expiredCsdFlagReturnsValidationError() {
        MockPacProvider pac = new MockPacProvider(
                new MockPacConfig(false, false, true, LATENCY));

        PacResult<Timbre> result = pac.stamp(SealedCfdi.parse(XML).orElseThrow());

        assertThat(result).isInstanceOf(PacResult.Err.class);
        PacError error = ((PacResult.Err<Timbre>) result).error();
        assertThat(error.code()).isEqualTo(PacError.Code.VALIDATION);
        assertThat(error.message()).contains("vencido");
    }

    @Test
    @DisplayName("AC3: bandera timeoutFailure devuelve TIMEOUT dentro de la cota")
    void timeoutFlagReturnsTimeoutWithinBound() {
        MockPacProvider pac = new MockPacProvider(
                new MockPacConfig(false, true, false, LATENCY));
        SealedCfdi xml = SealedCfdi.parse(XML).orElseThrow();

        long started = System.nanoTime();
        PacResult<Timbre> result = pac.stamp(xml);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Timbre>) result).error().code())
                .isEqualTo(PacError.Code.TIMEOUT);
        assertThat(elapsed).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    @DisplayName("Sin banderas el timbre queda verificable como TIMBRADO")
    void defaultStampStaysVerifiable() {
        MockPacProvider pac = new MockPacProvider();
        Timbre timbre = pac.stamp(SealedCfdi.parse(XML).orElseThrow()).orElseThrow();
        CfdiUuid uuid = CfdiUuid.parse(timbre.uuid()).orElseThrow();

        PacResult<VerifyEstado> result = pac.verify(uuid);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<VerifyEstado>) result).value())
                .isEqualTo(VerifyEstado.TIMBRADO);
    }

    @Test
    @DisplayName("Integracion: servicio con duplicateFailure no guarda folio")
    void serviceDuplicateFlagStoresNoFolio() {
        InMemoryFolioStore store = new InMemoryFolioStore();
        CfdiStampService service = service(
                new MockPacProvider(new MockPacConfig(true, false, false, LATENCY)), store);

        PacResult<Folio> result = service.stamp(validRequest(), validCsd(), NOW);

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code())
                .isEqualTo(PacError.Code.DUPLICATE);
        assertThat(store.count()).isZero();
    }

    @Test
    @DisplayName("Integracion: servicio con timeoutFailure no guarda folio")
    void serviceTimeoutFlagStoresNoFolio() {
        InMemoryFolioStore store = new InMemoryFolioStore();
        CfdiStampService service = service(
                new MockPacProvider(new MockPacConfig(false, true, false, LATENCY)), store);

        PacResult<Folio> result = service.stamp(validRequest(), validCsd(), NOW);

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code())
                .isEqualTo(PacError.Code.TIMEOUT);
        assertThat(store.count()).isZero();
    }

    @Test
    @DisplayName("Integracion: servicio sin banderas rechaza el segundo timbrado en el almacen, una sola fila")
    void serviceDefaultRepeatRejectedByStore() {
        InMemoryFolioStore store = new InMemoryFolioStore();
        CfdiStampService service = service(new MockPacProvider(), store);

        PacResult<Folio> first = service.stamp(validRequest(), validCsd(), NOW);
        PacResult<Folio> second = service.stamp(validRequest(), validCsd(), NOW);

        assertThat(first).isInstanceOf(PacResult.Ok.class);
        assertThat(second).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) second).error().code())
                .isEqualTo(PacError.Code.DUPLICATE);
        assertThat(store.count()).isEqualTo(1);
    }

    private CfdiStampService service(PacProvider pac, InMemoryFolioStore store) {
        return new CfdiStampService(
                pac,
                new MockCsdSealer(),
                new InMemoryReceptorCatalog(Set.of(rfc(RECEPTOR_RFC))),
                store);
    }

    private CfdiRequest validRequest() {
        return new CfdiRequest(
                EMISOR_RFC, RECEPTOR_RFC, new BigDecimal("100.00"), NOW, "Venta de tacos");
    }

    private CsdCertificate validCsd() {
        return new CsdCertificate(
                "3000",
                rfc(EMISOR_RFC),
                NOW.minusSeconds(86400L),
                NOW.plusSeconds(86400L));
    }

    private Rfc rfc(String raw) {
        return ((PacResult.Ok<Rfc>) Rfc.parse(raw)).value();
    }
}
