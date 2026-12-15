package fyi.bytesofjose.cfdi.cancel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import fyi.bytesofjose.cfdi.pac.MockPacProvider;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.stamp.CfdiRequest;
import fyi.bytesofjose.cfdi.stamp.CfdiStampService;
import fyi.bytesofjose.cfdi.stamp.CsdCertificate;
import fyi.bytesofjose.cfdi.stamp.Folio;
import fyi.bytesofjose.cfdi.stamp.FolioEstado;
import fyi.bytesofjose.cfdi.stamp.FolioStore;
import fyi.bytesofjose.cfdi.stamp.InMemoryFolioStore;
import fyi.bytesofjose.cfdi.stamp.InMemoryReceptorCatalog;
import fyi.bytesofjose.cfdi.stamp.MockCsdSealer;
import fyi.bytesofjose.cfdi.stamp.Rfc;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CfdiCancelServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");
    private static final String EMISOR_RFC = "AAA010101AAA";
    private static final String RECEPTOR_RFC = "BBB020202BBB";

    @Test
    @DisplayName("AC1: UUID timbrado con motivo queda cancelado y el estado se persiste en el folio")
    void timbradoUuidWithMotivoBecomesCanceladoPersisted() {
        MockPacProvider pac = new MockPacProvider();
        InMemoryFolioStore store = new InMemoryFolioStore();
        Folio stamped = stampedFolio(pac, store);
        CfdiCancelService service = new CfdiCancelService(pac, store);

        PacResult<Folio> result = service.cancel(stamped.uuid().value(), "02");

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        Folio folio = ((PacResult.Ok<Folio>) result).value();
        assertThat(folio.estado()).isEqualTo(FolioEstado.CANCELADO);
        assertThat(folio.motivoCancelacion()).isEqualTo("02");
        assertThat(folio.motivoRechazo()).isNull();
        Folio persisted = store.findByUuid(stamped.uuid()).orElseThrow();
        assertThat(persisted.estado()).isEqualTo(FolioEstado.CANCELADO);
        assertThat(persisted.motivoCancelacion()).isEqualTo("02");
        assertThat(store.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("AC2: veredicto rechazado mantiene el folio timbrado y guarda el motivo de rechazo")
    void rejectedVerdictKeepsTimbradoAndStoresReason() {
        MockPacProvider pac = new MockPacProvider();
        InMemoryFolioStore store = new InMemoryFolioStore();
        Folio stamped = stampedFolio(pac, store);
        CfdiCancelService service = new CfdiCancelService(pac, store);

        PacResult<Folio> result = service.cancel(stamped.uuid().value(), "99");

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        Folio folio = ((PacResult.Ok<Folio>) result).value();
        assertThat(folio.estado()).isEqualTo(FolioEstado.TIMBRADO);
        assertThat(folio.motivoRechazo()).isEqualTo("99");
        Folio persisted = store.findByUuid(stamped.uuid()).orElseThrow();
        assertThat(persisted.estado()).isEqualTo(FolioEstado.TIMBRADO);
        assertThat(persisted.motivoRechazo()).isEqualTo("99");
        assertThat(store.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("AC3: cancelar dos veces un UUID ya cancelado tiene éxito idempotente sin fila duplicada")
    void alreadyCancelledSucceedsIdempotently() {
        MockPacProvider pac = new MockPacProvider();
        InMemoryFolioStore store = new InMemoryFolioStore();
        Folio stamped = stampedFolio(pac, store);
        CfdiCancelService service = new CfdiCancelService(pac, store);

        PacResult<Folio> first = service.cancel(stamped.uuid().value(), "02");
        PacResult<Folio> second = service.cancel(stamped.uuid().value(), "02");
        PacResult<Folio> third = service.cancel(stamped.uuid().value(), "04");

        assertThat(first).isInstanceOf(PacResult.Ok.class);
        assertThat(second).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<Folio>) second).value().estado()).isEqualTo(FolioEstado.CANCELADO);
        assertThat(third).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<Folio>) third).value().motivoCancelacion()).isEqualTo("02");
        assertThat(store.findByUuid(stamped.uuid()).orElseThrow().estado())
                .isEqualTo(FolioEstado.CANCELADO);
        assertThat(store.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("UUID mal formado devuelve error tipado VALIDATION")
    void malformedUuidReturnsValidation() {
        CfdiCancelService service = new CfdiCancelService(new MockPacProvider(), new InMemoryFolioStore());

        PacResult<Folio> result = service.cancel("no-es-uuid", "02");

        assertCode(result, PacError.Code.VALIDATION);
    }

    @Test
    @DisplayName("Motivo mal formado devuelve error tipado VALIDATION")
    void malformedMotivoReturnsValidation() {
        MockPacProvider pac = new MockPacProvider();
        InMemoryFolioStore store = new InMemoryFolioStore();
        Folio stamped = stampedFolio(pac, store);
        CfdiCancelService service = new CfdiCancelService(pac, store);

        PacResult<Folio> result = service.cancel(stamped.uuid().value(), "2");

        assertCode(result, PacError.Code.VALIDATION);
        assertThat(store.findByUuid(stamped.uuid()).orElseThrow().estado())
                .isEqualTo(FolioEstado.TIMBRADO);
    }

    @Test
    @DisplayName("UUID desconocido devuelve NOT_FOUND sin crash y sin tocar el almacén")
    void unknownUuidReturnsNotFoundWithoutCrash() {
        InMemoryFolioStore store = new InMemoryFolioStore();
        CfdiCancelService service = new CfdiCancelService(new MockPacProvider(), store);

        PacResult<Folio>[] holder = new PacResult[1];
        assertThatCode(() -> holder[0] = service.cancel(UUID.randomUUID().toString(), "02"))
                .doesNotThrowAnyException();

        assertCode(holder[0], PacError.Code.NOT_FOUND);
        assertThat(store.count()).isZero();
    }

    private Folio stampedFolio(MockPacProvider pac, FolioStore store) {
        CfdiStampService stampService = new CfdiStampService(
                pac,
                new MockCsdSealer(),
                new InMemoryReceptorCatalog(Set.of(rfc(RECEPTOR_RFC))),
                store);
        CfdiRequest request = new CfdiRequest(
                EMISOR_RFC, RECEPTOR_RFC, new BigDecimal("100.00"), NOW, "Venta de tacos");
        CsdCertificate csd = new CsdCertificate(
                "3000",
                rfc(EMISOR_RFC),
                NOW.minusSeconds(86400L),
                NOW.plusSeconds(86400L));
        PacResult<Folio> result = stampService.stamp(request, csd, NOW);
        return ((PacResult.Ok<Folio>) result).value();
    }

    private Rfc rfc(String raw) {
        return ((PacResult.Ok<Rfc>) Rfc.parse(raw)).value();
    }

    private void assertCode(PacResult<Folio> result, PacError.Code code) {
        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code()).isEqualTo(code);
    }
}
