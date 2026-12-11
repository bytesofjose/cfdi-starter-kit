package fyi.bytesofjose.cfdi.pac;

public sealed interface PacResult<T> {

    record Ok<T>(T value) implements PacResult<T> {
    }

    record Err<T>(PacError error) implements PacResult<T> {
    }

    default T orElseThrow() {
        return switch (this) {
            case Ok<T> ok -> ok.value();
            case Err<T> err ->
                    throw new IllegalStateException(
                            "[" + err.error().code() + "] " + err.error().message());
        };
    }
}
