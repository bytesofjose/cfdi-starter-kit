package fyi.bytesofjose.cfdi.stamp;

import static org.assertj.core.api.Assertions.assertThat;

import fyi.bytesofjose.cfdi.dto.v40.CancelOutcome;
import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.MockPacProvider;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacProvider;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.pac.SealedCfdi;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CfdiStampServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");
    private static final String EMISOR_RFC = "AAA010101AAA";
    private static final String RECEPTOR_RFC = "BBB020202BBB";
    private static final String UNKNOWN_RFC = "XAXX010101000";

    @Test
    @DisplayName("AC1: venta válida timbrada vía mock guarda UUID con estado timbrado y XML persistido")
    void validSaleIsStampedAndStored() {
        InMemoryFolioStore store = new InMemoryFolioStore();
        CfdiStampService service = service(new MockPacProvider(), store);

        PacResult<Folio> result = service.stamp(validRequest(), validCsd(), NOW);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        Folio folio = ((PacResult.Ok<Folio>) result).value();
        assertThat(folio.estado()).isEqualTo(FolioEstado.TIMBRADO);
        assertThat(folio.uuid().value()).isNotBlank();
        assertThat(folio.xml()).contains("Version=\"4.0\"");
        assertThat(folio.xml()).contains("Rfc=\"BBB020202BBB\"");
        assertThat(folio.xml()).contains("Sello=\"");
        assertThat(store.count()).isEqualTo(1);
        assertThat(store.findByUuid(folio.uuid())).contains(folio);
    }

    @Test
    @DisplayName("AC2: payload duplicado devuelve error duplicado y existe una sola fila de folio")
    void duplicatePayloadYieldsOneFolioRow() {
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

    @Test
    @DisplayName("AC3: CSD vencido devuelve error de validación antes de cualquier llamada al PAC")
    void expiredCsdRejectedBeforePacCall() {
        AtomicInteger pacCalls = new AtomicInteger();
        PacProvider counting = countingPac(pacCalls);
        CfdiStampService service = service(counting, new InMemoryFolioStore());
        CsdCertificate expired = new CsdCertificate(
                "3000",
                rfc(EMISOR_RFC),
                Instant.parse("2020-01-01T00:00:00Z"),
                Instant.parse("2021-01-01T00:00:00Z"));

        PacResult<Folio> result = service.stamp(validRequest(), expired, NOW);

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code())
                .isEqualTo(PacError.Code.VALIDATION);
        assertThat(pacCalls.get()).isZero();
    }

    @Test
    @DisplayName("AC4: RFC de receptor desconocido es rechazado con error tipado")
    void unknownReceptorRfcRejected() {
        InMemoryFolioStore store = new InMemoryFolioStore();
        CfdiStampService service = service(new MockPacProvider(), store);
        CfdiRequest request = new CfdiRequest(
                EMISOR_RFC, UNKNOWN_RFC, new BigDecimal("100.00"), NOW, "Venta");

        PacResult<Folio> result = service.stamp(request, validCsd(), NOW);

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code())
                .isEqualTo(PacError.Code.VALIDATION);
        assertThat(store.count()).isZero();
    }

    @Test
    @DisplayName("RFC con formato inválido es rechazado con error tipado")
    void malformedRfcRejected() {
        CfdiStampService service = service(new MockPacProvider(), new InMemoryFolioStore());
        CfdiRequest request = new CfdiRequest(
                "no-es-rfc", RECEPTOR_RFC, new BigDecimal("100.00"), NOW, "Venta");

        PacResult<Folio> result = service.stamp(request, validCsd(), NOW);

        assertCode(result, PacError.Code.VALIDATION);
    }

    @Test
    @DisplayName("Emisión mayor de 72h es rechazada antes del timbrado")
    void emissionOlderThan72hRejected() {
        AtomicInteger pacCalls = new AtomicInteger();
        CfdiStampService service = service(countingPac(pacCalls), new InMemoryFolioStore());
        CfdiRequest request = new CfdiRequest(
                EMISOR_RFC,
                RECEPTOR_RFC,
                new BigDecimal("100.00"),
                NOW.minusSeconds(73L * 3600L),
                "Venta");

        PacResult<Folio> result = service.stamp(request, validCsd(), NOW);

        assertCode(result, PacError.Code.VALIDATION);
        assertThat(pacCalls.get()).isZero();
    }

    @Test
    @DisplayName("Total no positivo es rechazado con error tipado")
    void nonPositiveTotalRejected() {
        CfdiStampService service = service(new MockPacProvider(), new InMemoryFolioStore());
        CfdiRequest request = new CfdiRequest(
                EMISOR_RFC, RECEPTOR_RFC, BigDecimal.ZERO, NOW, "Venta");

        PacResult<Folio> result = service.stamp(request, validCsd(), NOW);

        assertCode(result, PacError.Code.VALIDATION);
    }

    @Test
    @DisplayName("CSD aún no vigente devuelve error de validación")
    void notYetValidCsdRejected() {
        CfdiStampService service = service(new MockPacProvider(), new InMemoryFolioStore());
        CsdCertificate future = new CsdCertificate(
                "3000",
                rfc(EMISOR_RFC),
                NOW.plusSeconds(3600L),
                NOW.plusSeconds(86400L));

        PacResult<Folio> result = service.stamp(validRequest(), future, NOW);

        assertCode(result, PacError.Code.VALIDATION);
    }

    @Test
    @DisplayName("El XML escapa caracteres especiales del concepto")
    void xmlEscapesConcept() {
        CfdiRequest request = new CfdiRequest(
                EMISOR_RFC,
                RECEPTOR_RFC,
                new BigDecimal("100.00"),
                NOW,
                "Tacos & \"salsa\" <picante>");
        Rfc emisor = rfc(EMISOR_RFC);
        Rfc receptor = rfc(RECEPTOR_RFC);

        String xml = new CfdiXmlBuilder().build(request, emisor, receptor);

        assertThat(xml).contains("Tacos &amp; &quot;salsa&quot; &lt;picante&gt;");
        assertThat(xml).doesNotContain("<picante>");
    }

    private CfdiStampService service(PacProvider pac, FolioStore store) {
        return new CfdiStampService(
                pac,
                new MockCsdSealer(),
                new InMemoryReceptorCatalog(Set.of(rfc(RECEPTOR_RFC))),
                store);
    }

    private PacProvider countingPac(AtomicInteger calls) {
        MockPacProvider delegate = new MockPacProvider();
        return new PacProvider() {
            @Override
            public PacResult<Timbre> stamp(SealedCfdi sealedXml) {
                calls.incrementAndGet();
                return delegate.stamp(sealedXml);
            }

            @Override
            public PacResult<VerifyEstado> verify(CfdiUuid uuid) {
                return delegate.verify(uuid);
            }

            @Override
            public PacResult<CancelOutcome> cancel(
                    CfdiUuid uuid, fyi.bytesofjose.cfdi.pac.CancelMotivo motivo) {
                return delegate.cancel(uuid, motivo);
            }
        };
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

    private void assertCode(PacResult<Folio> result, PacError.Code code) {
        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code()).isEqualTo(code);
    }
}
