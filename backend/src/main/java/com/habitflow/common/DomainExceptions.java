package com.habitflow.common;

public final class DomainExceptions {
    private DomainExceptions() {
    }

    public static class NotFound extends RuntimeException {
        public NotFound(String message) { super(message); }
    }

    public static class Conflict extends RuntimeException {
        public Conflict(String message) { super(message); }
    }

    public static class InvalidRequest extends RuntimeException {
        public InvalidRequest(String message) { super(message); }
    }

    public static class InvalidCredentials extends RuntimeException {
        public InvalidCredentials() { super("Invalid email or password"); }
    }
}
