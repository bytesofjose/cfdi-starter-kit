package fyi.bytesofjose.cfdi.pac;

import java.time.Duration;
import java.util.Objects;

public record MockPacConfig(
        boolean duplicateFailure,
        boolean timeoutFailure,
        boolean expiredCsdFailure,
        Duration simulatedLatency) {

    public MockPacConfig {
        Objects.requireNonNull(simulatedLatency, "simulatedLatency");
        if (simulatedLatency.isNegative()) {
            throw new IllegalArgumentException("simulatedLatency must not be negative");
        }
    }

    public static MockPacConfig defaults() {
        return new MockPacConfig(false, false, false, Duration.ofMillis(100));
    }
}
