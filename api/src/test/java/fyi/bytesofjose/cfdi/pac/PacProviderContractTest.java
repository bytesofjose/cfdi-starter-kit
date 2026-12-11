package fyi.bytesofjose.cfdi.pac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import fyi.bytesofjose.cfdi.dto.v40.CancelEstado;
import fyi.bytesofjose.cfdi.dto.v40.CancelOutcome;
import fyi.bytesofjose.cfdi.dto.v40.Timbre;
import fyi.bytesofjose.cfdi.dto.v40.VerifyEstado;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public abstract class PacProviderContractTest {

    protected abstract PacProvider provider();

    @Test
    @DisplayName("AC1: stamp devuelve un Timbre con UUID y sello SAT")
    void stampReturnsTimbreWithUuidAndSatSeal() {
        SealedCfdi xml = SealedCfdi.parse("<cfdi:Comprobante></cfdi:Comprobante>").orElseThrow();

        PacResult<Timbre> result = provider().stamp(xml);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        Timbre timbre = ((PacResult.Ok<Timbre>) result).value();
        assertThat(timbre.uuid()).isNotBlank();
        assertThat(timbre.selloSat()).isNotBlank();
    }

    @Test
    @DisplayName("AC1: el fallo de stamp es un error tipado, nunca una excepción cruda")
    void stampFailureIsTypedError() {
        SealedCfdi xml = SealedCfdi.parse("<reject></reject>").orElseThrow();

        PacResult<Timbre> result = provider().stamp(xml);

        assertThat(result).isInstanceOf(PacResult.Err.class);
        PacError error = ((PacResult.Err<Timbre>) result).error();
        assertThat(error.code()).isIn((Object[]) PacError.Code.values());
        assertThat(error.message()).isNotBlank();
    }

    @Test
    @DisplayName("AC2: verify de un uuid desconocido devuelve not-found, nunca una excepción cruda")
    void verifyUnknownUuidReturnsNotFound() {
        CfdiUuid uuid = CfdiUuid.parse("11111111-1111-1111-1111-111111111111").orElseThrow();

        assertThatCode(() -> provider().verify(uuid))
                .doesNotThrowAnyException();

        PacResult<VerifyEstado> result = provider().verify(uuid);
        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<VerifyEstado>) result).error().code())
                .isEqualTo(PacError.Code.NOT_FOUND);
    }

    @Test
    @DisplayName("AC2: verify de un uuid conocido devuelve su estado")
    void verifyKnownUuidReturnsEstado() {
        CfdiUuid uuid = CfdiUuid.parse("00000000-0000-0000-0000-000000000001").orElseThrow();

        PacResult<VerifyEstado> result = provider().verify(uuid);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<VerifyEstado>) result).value())
                .isEqualTo(VerifyEstado.TIMBRADO);
    }

    @Test
    @DisplayName("AC3: cancel rechazado por SAT devuelve un veredicto de rechazo tipado")
    void cancelRejectedYieldsTypedVerdict() {
        CfdiUuid uuid = CfdiUuid.parse("00000000-0000-0000-0000-000000000001").orElseThrow();
        CancelMotivo motivo = CancelMotivo.parse("99").orElseThrow();

        PacResult<CancelOutcome> result = provider().cancel(uuid, motivo);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        CancelOutcome outcome = ((PacResult.Ok<CancelOutcome>) result).value();
        assertThat(outcome.estado()).isEqualTo(CancelEstado.RECHAZADO);
        assertThat(outcome.motivo()).isEqualTo(motivo.code());
    }

    @Test
    @DisplayName("AC3: cancel aceptado devuelve el veredicto cancelado")
    void cancelAcceptedYieldsCancelado() {
        CfdiUuid uuid = CfdiUuid.parse("00000000-0000-0000-0000-000000000001").orElseThrow();
        CancelMotivo motivo = CancelMotivo.parse("02").orElseThrow();

        PacResult<CancelOutcome> result = provider().cancel(uuid, motivo);

        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<CancelOutcome>) result).value().estado())
                .isEqualTo(CancelEstado.CANCELADO);
    }
}
