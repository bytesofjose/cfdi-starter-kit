package fyi.bytesofjose.cfdi.stamp;

import fyi.bytesofjose.cfdi.pac.PacError;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.pac.SealedCfdi;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;

public class MockCsdSealer implements CsdSealer {

    @Override
    public PacResult<SealedCfdi> seal(String xml, CsdCertificate csd, Instant now) {
        if (csd == null || csd.notBefore() == null || csd.notAfter() == null) {
            return validation("el certificado CSD es inválido");
        }
        if (now.isBefore(csd.notBefore())) {
            return validation("el certificado CSD aún no está vigente");
        }
        if (now.isAfter(csd.notAfter())) {
            return validation("el certificado CSD está vencido");
        }
        String seal = Base64.getEncoder()
                .encodeToString(sha256(xml + "|" + csd.serialNumber()));
        String sealedXml = xml.replaceFirst(
                "<cfdi:Comprobante ",
                "<cfdi:Comprobante Sello=\"" + seal + "\" NoCertificado=\"" + csd.serialNumber() + "\" ");
        return SealedCfdi.parse(sealedXml);
    }

    private byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private PacResult<SealedCfdi> validation(String message) {
        return new PacResult.Err<>(new PacError(PacError.Code.VALIDATION, message));
    }
}
