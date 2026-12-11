package fyi.bytesofjose.cfdi.pac;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValueObjectTest {

    @Test
    @DisplayName("SealedCfdi rechaza null, vacío y contenido que no es XML con VALIDATION")
    void sealedCfdiRejectsBadInput() {
        assertValidation(SealedCfdi.parse(null));
        assertValidation(SealedCfdi.parse("   "));
        assertValidation(SealedCfdi.parse("not xml"));
    }

    @Test
    @DisplayName("SealedCfdi acepta contenido con forma de XML")
    void sealedCfdiAcceptsXml() {
        PacResult<SealedCfdi> result = SealedCfdi.parse("<cfdi:Comprobante/>");
        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<SealedCfdi>) result).value().xml())
                .isEqualTo("<cfdi:Comprobante/>");
    }

    @Test
    @DisplayName("CfdiUuid rechaza valores mal formados con VALIDATION")
    void cfdiUuidRejectsMalformed() {
        assertValidation(CfdiUuid.parse(null));
        assertValidation(CfdiUuid.parse("not-a-uuid"));
        assertValidation(CfdiUuid.parse("123"));
    }

    @Test
    @DisplayName("CfdiUuid acepta un UUID canónico")
    void cfdiUuidAcceptsCanonical() {
        PacResult<CfdiUuid> result =
                CfdiUuid.parse("00000000-0000-0000-0000-000000000001");
        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<CfdiUuid>) result).value().value())
                .isEqualTo("00000000-0000-0000-0000-000000000001");
    }

    @Test
    @DisplayName("CancelMotivo rechaza todo lo que no sea un código Anexo 20 de 2 dígitos")
    void cancelMotivoRejectsBadCode() {
        assertValidation(CancelMotivo.parse(null));
        assertValidation(CancelMotivo.parse(""));
        assertValidation(CancelMotivo.parse("2"));
        assertValidation(CancelMotivo.parse("002"));
        assertValidation(CancelMotivo.parse("ab"));
    }

    @Test
    @DisplayName("CancelMotivo acepta un código Anexo 20 de 2 dígitos")
    void cancelMotivoAcceptsTwoDigits() {
        PacResult<CancelMotivo> result = CancelMotivo.parse("02");
        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<CancelMotivo>) result).value().code())
                .isEqualTo("02");
    }

    @Test
    @DisplayName("La taxonomía de errores contiene todos los códigos requeridos")
    void taxonomyCarriesMandatedCodes() {
        assertThat(PacError.Code.values())
                .containsExactly(
                        PacError.Code.VALIDATION,
                        PacError.Code.AUTH,
                        PacError.Code.DUPLICATE,
                        PacError.Code.TIMEOUT,
                        PacError.Code.NOT_FOUND);
    }

    private void assertValidation(PacResult<?> result) {
        assertThat(result).isInstanceOf(PacResult.Err.class);
        assertThat(((PacResult.Err<?>) result).error().code())
                .isEqualTo(PacError.Code.VALIDATION);
    }
}
