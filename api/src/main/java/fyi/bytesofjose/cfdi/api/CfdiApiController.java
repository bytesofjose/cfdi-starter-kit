package fyi.bytesofjose.cfdi.api;

import fyi.bytesofjose.cfdi.cancel.CfdiCancelService;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.stamp.CfdiRequest;
import fyi.bytesofjose.cfdi.stamp.CfdiStampService;
import fyi.bytesofjose.cfdi.stamp.CsdCertificate;
import fyi.bytesofjose.cfdi.stamp.Folio;
import fyi.bytesofjose.cfdi.stamp.Rfc;
import fyi.bytesofjose.cfdi.verify.CfdiVerifyService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CfdiApiController {

    public record StampRequest(String emisorRfc, String receptorRfc, BigDecimal total, String concepto) {
    }

    public record StampResponse(
            String uuid, String estado, String emisorRfc, String receptorRfc, BigDecimal total) {
    }

    public record EstadoResponse(String uuid, String estado) {
    }

    public record CancelRequest(String motivo) {
    }

    public record ApiError(String code, String message) {
    }

    private final CfdiStampService stampService;
    private final CfdiVerifyService verifyService;
    private final CfdiCancelService cancelService;

    public CfdiApiController(
            CfdiStampService stampService,
            CfdiVerifyService verifyService,
            CfdiCancelService cancelService) {
        this.stampService = stampService;
        this.verifyService = verifyService;
        this.cancelService = cancelService;
    }

    @PostMapping("/stamp")
    public ResponseEntity<?> stamp(@RequestBody StampRequest request) {
        Instant now = Instant.now();
        PacResult<Rfc> emisor = Rfc.parse(request.emisorRfc());
        if (emisor instanceof PacResult.Err<Rfc> err) {
            return error(err.error());
        }
        CsdCertificate csd = new CsdCertificate(
                "3000",
                ((PacResult.Ok<Rfc>) emisor).value(),
                now.minus(Duration.ofDays(1)),
                now.plus(Duration.ofDays(365)));
        CfdiRequest cfdiRequest = new CfdiRequest(
                request.emisorRfc(), request.receptorRfc(), request.total(), now, request.concepto());
        PacResult<Folio> result = stampService.stamp(cfdiRequest, csd, now);
        return switch (result) {
            case PacResult.Ok<Folio> ok -> {
                Folio folio = ok.value();
                yield ResponseEntity.ok(new StampResponse(
                        folio.uuid().value(),
                        folio.estado().name().toLowerCase(Locale.ROOT),
                        folio.emisorRfc().value(),
                        folio.receptorRfc().value(),
                        folio.total()));
            }
            case PacResult.Err<Folio> err -> error(err.error());
        };
    }

    @GetMapping("/verify/{uuid}")
    public ResponseEntity<?> verify(@PathVariable String uuid) {
        PacResult<VerifyEstado> result = verifyService.verify(uuid);
        return switch (result) {
            case PacResult.Ok<VerifyEstado> ok -> ResponseEntity.ok(
                    new EstadoResponse(uuid, ok.value().name().toLowerCase(Locale.ROOT)));
            case PacResult.Err<VerifyEstado> err -> error(err.error());
        };
    }

    @PostMapping("/cancel/{uuid}")
    public ResponseEntity<?> cancel(
            @PathVariable String uuid, @RequestBody CancelRequest request) {
        PacResult<Folio> result = cancelService.cancel(uuid, request.motivo());
        return switch (result) {
            case PacResult.Ok<Folio> ok -> ResponseEntity.ok(new EstadoResponse(
                    ok.value().uuid().value(),
                    ok.value().estado().name().toLowerCase(Locale.ROOT)));
            case PacResult.Err<Folio> err -> error(err.error());
        };
    }

    private ResponseEntity<ApiError> error(PacError pacError) {
        HttpStatus status =
                switch (pacError.code()) {
                    case VALIDATION -> HttpStatus.BAD_REQUEST;
                    case AUTH -> HttpStatus.UNAUTHORIZED;
                    case DUPLICATE -> HttpStatus.CONFLICT;
                    case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
                    case NOT_FOUND -> HttpStatus.NOT_FOUND;
                };
        return ResponseEntity.status(status)
                .body(new ApiError(pacError.code().name(), pacError.message()));
    }
}
