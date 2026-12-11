package fyi.bytesofjose.cfdi.pac;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValueObjectTest {

    @Test
    @DisplayName("SealedCfdi rejects null, blank and non-XML content with VALIDATION")
    void sealedCfdiRejectsBadInput() {
        assertValidation(SealedCfdi.parse(null));
        assertValidation(SealedCfdi.parse("   "));
        assertValidation(SealedCfdi.parse("not xml"));
    }

    @Test
    @DisplayName("SealedCfdi accepts XML-looking content")
    void sealedCfdiAcceptsXml() {
        PacResult<SealedCfdi> result = SealedCfdi.parse("<cfdi:Comprobante/>");
        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<SealedCfdi>) result).value().xml())
                .isEqualTo("<cfdi:Comprobante/>");
    }

    @Test
    @DisplayName("CfdiUuid rejects malformed values with VALIDATION")
    void cfdiUuidRejectsMalformed() {
        assertValidation(CfdiUuid.parse(null));
        assertValidation(CfdiUuid.parse("not-a-uuid"));
        assertValidation(CfdiUuid.parse("123"));
    }

    @Test
    @DisplayName("CfdiUuid accepts a canonical UUID")
    void cfdiUuidAcceptsCanonical() {
        PacResult<CfdiUuid> result =
                CfdiUuid.parse("00000000-0000-0000-0000-000000000001");
        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<CfdiUuid>) result).value().value())
                .isEqualTo("00000000-0000-0000-0000-000000000001");
    }

    @Test
    @DisplayName("CancelMotivo rejects anything outside a 2-digit Anexo 20 code")
    void cancelMotivoRejectsBadCode() {
        assertValidation(CancelMotivo.parse(null));
        assertValidation(CancelMotivo.parse(""));
        assertValidation(CancelMotivo.parse("2"));
        assertValidation(CancelMotivo.parse("002"));
        assertValidation(CancelMotivo.parse("ab"));
    }

    @Test
    @DisplayName("CancelMotivo accepts a 2-digit Anexo 20 code")
    void cancelMotivoAcceptsTwoDigits() {
        PacResult<CancelMotivo> result = CancelMotivo.parse("02");
        assertThat(result).isInstanceOf(PacResult.Ok.class);
        assertThat(((PacResult.Ok<CancelMotivo>) result).value().code())
                .isEqualTo("02");
    }

    @Test
    @DisplayName("Error taxonomy carries every mandated code")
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
