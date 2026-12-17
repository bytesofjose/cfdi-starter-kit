package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class JdbcFolioStore implements FolioStore {

    private final JdbcTemplate jdbc;

    private final RowMapper<Folio> folioMapper =
            (rs, rowNum) ->
                    new Folio(
                            CfdiUuid.parse(rs.getString("uuid")).orElseThrow(),
                            rfc(rs, "rfc_emisor"),
                            rfc(rs, "rfc_receptor"),
                            rs.getBigDecimal("total"),
                            FolioEstado.valueOf(rs.getString("estado")),
                            rs.getString("xml_content"),
                            instant(rs, "creado_en"),
                            rs.getString("motivo_cancelacion"),
                            rs.getString("motivo_rechazo"));

    public JdbcFolioStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public synchronized PacResult<Folio> save(Folio folio) {
        try {
            jdbc.update(
                    "INSERT INTO folios"
                            + " (uuid, rfc_emisor, rfc_receptor, total, estado, xml_content, creado_en,"
                            + " motivo_cancelacion, motivo_rechazo)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    folio.uuid().value(),
                    folio.emisorRfc().value(),
                    folio.receptorRfc().value(),
                    folio.total(),
                    folio.estado().name(),
                    folio.xml(),
                    Timestamp.from(folio.creadoEn()),
                    folio.motivoCancelacion(),
                    folio.motivoRechazo());
        } catch (DuplicateKeyException ex) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.DUPLICATE, "el folio ya existe para este UUID"));
        }
        return new PacResult.Ok<>(folio);
    }

    @Override
    public synchronized PacResult<Folio> update(Folio folio) {
        int rows =
                jdbc.update(
                        "UPDATE folios SET estado = ?, motivo_cancelacion = ?, motivo_rechazo = ?"
                                + " WHERE uuid = ?",
                        folio.estado().name(),
                        folio.motivoCancelacion(),
                        folio.motivoRechazo(),
                        folio.uuid().value());
        if (rows == 0) {
            return new PacResult.Err<>(
                    new PacError(PacError.Code.NOT_FOUND, "el folio no existe para este UUID"));
        }
        return new PacResult.Ok<>(folio);
    }

    @Override
    public synchronized Optional<Folio> findByUuid(CfdiUuid uuid) {
        List<Folio> found =
                jdbc.query("SELECT * FROM folios WHERE uuid = ?", folioMapper, uuid.value());
        return found.stream().findFirst();
    }

    @Override
    public synchronized int count() {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM folios", Long.class);
        return total == null ? 0 : total.intValue();
    }

    private Rfc rfc(ResultSet rs, String column) throws SQLException {
        return Rfc.parse(rs.getString(column)).orElseThrow();
    }

    private java.time.Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
