package fyi.bytesofjose.cfdi.stamp;

import java.time.Instant;

public record CsdCertificate(String serialNumber, Rfc ownerRfc, Instant notBefore, Instant notAfter) {
}
