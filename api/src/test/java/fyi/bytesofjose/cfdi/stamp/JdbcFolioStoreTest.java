package fyi.bytesofjose.cfdi.stamp;

import static org.assertj.core.api.Assertions.assertThat;

import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import java.math.BigDecimal;
import java.time.Instant;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JdbcFolioStoreTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

    private JdbcFolioStore store;

    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:folio" + System.nanoTime() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        Flyway.configure().dataSource(dataSource).load().migrate();
        store = new JdbcFolioStore(new JdbcTemplate(dataSource));
    }

    @Test
    @DisplayName("AC1: folio guardado es legible por UUID con estado timbrado y todos sus campos")
    void savedFolioReadableByUuid() {
        Folio folio = folio("11111111-1111-1111-1111-111111111111");

        PacResult<Folio> saved = store.save(folio);

        assertThat(saved).isInstanceOf(PacResult.Ok.class);
        assertFolioEquals(folio, store.findByUuid(folio.uuid()).orElseThrow());
        assertThat(store.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Guardar dos veces el mismo UUID devuelve DUPLICATE y una sola fila")
    void duplicateSaveYieldsOneRow() {
        Folio folio = folio("22222222-2222-2222-2222-222222222222");
        store.save(folio);

        PacResult<Folio> second = store.save(folio);

        assertThat(second).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) second).error().code()).isEqualTo(PacError.Code.DUPLICATE);
        assertThat(store.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("AC2: update aplica el veredicto de cancelacion sin borrar la fila")
    void updateAppliesCancelVerdict() {
        Folio folio = folio("33333333-3333-3333-3333-333333333333");
        store.save(folio);
        Folio cancelled = new Folio(
                folio.uuid(),
                folio.emisorRfc(),
                folio.receptorRfc(),
                folio.total(),
                FolioEstado.CANCELADO,
                folio.xml(),
                folio.creadoEn(),
                "02",
                null);

        PacResult<Folio> updated = store.update(cancelled);

        assertThat(updated).isInstanceOf(PacResult.Ok.class);
        assertFolioEquals(cancelled, store.findByUuid(folio.uuid()).orElseThrow());
        assertThat(store.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Update de un UUID inexistente devuelve NOT_FOUND")
    void updateMissingReturnsNotFound() {
        PacResult<Folio> result = store.update(folio("44444444-4444-4444-4444-444444444444"));

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<Folio>) result).error().code()).isEqualTo(PacError.Code.NOT_FOUND);
    }

    private void assertFolioEquals(Folio expected, Folio actual) {
        assertThat(actual.uuid().value()).isEqualTo(expected.uuid().value());
        assertThat(actual.emisorRfc()).isEqualTo(expected.emisorRfc());
        assertThat(actual.receptorRfc()).isEqualTo(expected.receptorRfc());
        assertThat(actual.total()).isEqualTo(expected.total());
        assertThat(actual.estado()).isEqualTo(expected.estado());
        assertThat(actual.xml()).isEqualTo(expected.xml());
        assertThat(actual.creadoEn()).isEqualTo(expected.creadoEn());
        assertThat(actual.motivoCancelacion()).isEqualTo(expected.motivoCancelacion());
        assertThat(actual.motivoRechazo()).isEqualTo(expected.motivoRechazo());
    }

    private Folio folio(String uuid) {
        return new Folio(
                CfdiUuid.parse(uuid).orElseThrow(),
                rfc("AAA010101AAA"),
                rfc("BBB020202BBB"),
                new BigDecimal("100.00"),
                FolioEstado.TIMBRADO,
                "<cfdi:Comprobante Sello=\"x\"></cfdi:Comprobante>",
                NOW,
                null,
                null);
    }

    private Rfc rfc(String raw) {
        return ((PacResult.Ok<Rfc>) Rfc.parse(raw)).value();
    }
}
