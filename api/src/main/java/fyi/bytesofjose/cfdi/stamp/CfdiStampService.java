package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacProvider;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.pac.SealedCfdi;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

public class CfdiStampService {

    static final Duration MAX_EMISSION_AGE = Duration.ofHours(72);

    private final PacProvider pac;
    private final CsdSealer sealer;
    private final ReceptorCatalog receptorCatalog;
    private final FolioStore folioStore;
    private final CfdiXmlBuilder xmlBuilder;

    public CfdiStampService(
            PacProvider pac, CsdSealer sealer, ReceptorCatalog receptorCatalog, FolioStore folioStore) {
        this(pac, sealer, receptorCatalog, folioStore, new CfdiXmlBuilder());
    }

    CfdiStampService(
            PacProvider pac,
            CsdSealer sealer,
            ReceptorCatalog receptorCatalog,
            FolioStore folioStore,
            CfdiXmlBuilder xmlBuilder) {
        this.pac = pac;
        this.sealer = sealer;
        this.receptorCatalog = receptorCatalog;
        this.folioStore = folioStore;
        this.xmlBuilder = xmlBuilder;
    }

    public PacResult<Folio> stamp(CfdiRequest request, CsdCertificate csd, Instant now) {
        PacResult<Rfc> emisorResult = Rfc.parse(request.emisorRfc());
        if (emisorResult instanceof PacResult.Err<Rfc> err) {
            return new PacResult.Err<>(err.error());
        }
        PacResult<Rfc> receptorResult = Rfc.parse(request.receptorRfc());
        if (receptorResult instanceof PacResult.Err<Rfc> err) {
            return new PacResult.Err<>(err.error());
        }
        Rfc emisor = ((PacResult.Ok<Rfc>) emisorResult).value();
        Rfc receptor = ((PacResult.Ok<Rfc>) receptorResult).value();

        if (!receptorCatalog.isKnown(receptor)) {
            return validation("el RFC del receptor no existe");
        }
        if (request.total() == null || request.total().compareTo(BigDecimal.ZERO) <= 0) {
            return validation("el total debe ser mayor que cero");
        }
        if (request.fechaEmision() == null || request.concepto() == null || request.concepto().isBlank()) {
            return validation("la fecha de emisión y el concepto son requeridos");
        }
        if (Duration.between(request.fechaEmision(), now).compareTo(MAX_EMISSION_AGE) > 0) {
            return validation("la emisión supera las 72 horas permitidas para timbrar");
        }

        String xml = xmlBuilder.build(request, emisor, receptor);
        PacResult<SealedCfdi> sealedResult = sealer.seal(xml, csd, now);
        if (sealedResult instanceof PacResult.Err<SealedCfdi> err) {
            return new PacResult.Err<>(err.error());
        }
        SealedCfdi sealed = ((PacResult.Ok<SealedCfdi>) sealedResult).value();

        PacResult<Timbre> timbreResult = pac.stamp(sealed);
        if (timbreResult instanceof PacResult.Err<Timbre> err) {
            return new PacResult.Err<>(err.error());
        }
        Timbre timbre = ((PacResult.Ok<Timbre>) timbreResult).value();

        PacResult<CfdiUuid> uuidResult = CfdiUuid.parse(timbre.uuid());
        if (uuidResult instanceof PacResult.Err<CfdiUuid> err) {
            return new PacResult.Err<>(err.error());
        }
        CfdiUuid uuid = ((PacResult.Ok<CfdiUuid>) uuidResult).value();

        Folio folio = new Folio(
                uuid, emisor, receptor, request.total(), FolioEstado.TIMBRADO, sealed.xml(), now, null, null);
        return folioStore.save(folio);
    }

    private PacResult<Folio> validation(String message) {
        return new PacResult.Err<>(new PacError(PacError.Code.VALIDATION, message));
    }
}
