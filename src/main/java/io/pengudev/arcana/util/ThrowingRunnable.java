package io.pengudev.arcana.util;

@FunctionalInterface
public interface ThrowingRunnable<E extends Throwable> {

    void run() throws E;
}
