package fyi.bytesofjose.cfdi.dto.v40;

import java.time.Instant;

public record Timbre(String uuid, String selloSat, Instant fechaTimbrado, String noCertificadoSat) {
}
