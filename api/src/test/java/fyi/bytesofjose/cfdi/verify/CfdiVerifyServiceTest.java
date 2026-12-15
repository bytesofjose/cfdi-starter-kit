package fyi.bytesofjose.cfdi.verify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import fyi.bytesofjose.cfdi.pac.CancelMotivo;
import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.pac.MockPacProvider;
import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.pac.SealedCfdi;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CfdiVerifyServiceTest {

    @Test
    @DisplayName("AC1: UUID timbrado devuelve estado timbrado")
    void stampedUuidReturnsTimbrado() {
        MockPacProvider pac = new MockPacProvider();
        CfdiVerifyService service = new CfdiVerifyService(pac);
        String uuid = stamp(pac, "<cfdi:Comprobante>venta-1</cfdi:Comprobante>");

        PacResult<VerifyEstado> result = service.verify(uuid);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<VerifyEstado>) result).value())
                .isEqualTo(VerifyEstado.TIMBRADO);
    }

    @Test
    @DisplayName("AC2: UUID desconocido devuelve not-found sin crash")
    void unknownUuidReturnsNotFoundWithoutCrash() {
        CfdiVerifyService service = new CfdiVerifyService(new MockPacProvider());
        String unknownUuid = "11111111-1111-1111-1111-111111111111";

        assertThatCode(() -> service.verify(unknownUuid)).doesNotThrowAnyException();

        PacResult<VerifyEstado> result = service.verify(unknownUuid);
        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<VerifyEstado>) result).error().code())
                .isEqualTo(PacError.Code.NOT_FOUND);
    }

    @Test
    @DisplayName("AC3: UUID cancelado devuelve estado cancelado")
    void cancelledUuidReturnsCancelado() {
        MockPacProvider pac = new MockPacProvider();
        CfdiVerifyService service = new CfdiVerifyService(pac);
        String uuid = stamp(pac, "<cfdi:Comprobante>venta-cancelada</cfdi:Comprobante>");
        CfdiUuid cfdiUuid = CfdiUuid.parse(uuid).orElseThrow();
        CancelMotivo motivo = CancelMotivo.parse("02").orElseThrow();

        assertThat(pac.cancel(cfdiUuid, motivo)).isInstanceOf(PacResult.Ok.class);

        PacResult<VerifyEstado> result = service.verify(uuid);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<VerifyEstado>) result).value())
                .isEqualTo(VerifyEstado.CANCELADO);
    }

    @Test
    @DisplayName("UUID con formato inválido devuelve error de validación tipado")
    void malformedUuidReturnsTypedValidationError() {
        CfdiVerifyService service = new CfdiVerifyService(new MockPacProvider());

        PacResult<VerifyEstado> result = service.verify("no-es-uuid");

        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<VerifyEstado>) result).error().code())
                .isEqualTo(PacError.Code.VALIDATION);
    }

    private String stamp(MockPacProvider pac, String xml) {
        SealedCfdi sealed = SealedCfdi.parse(xml).orElseThrow();
        PacResult<Timbre> result = pac.stamp(sealed);
        return ((PacResult.Ok<Timbre>) result).value().uuid();
    }
}
