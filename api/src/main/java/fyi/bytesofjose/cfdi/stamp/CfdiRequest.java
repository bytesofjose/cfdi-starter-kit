package fyi.bytesofjose.cfdi.stamp;

import java.math.BigDecimal;
import java.time.Instant;

public record CfdiRequest(
        String emisorRfc, String receptorRfc, BigDecimal total, Instant fechaEmision, String concepto) {
}
