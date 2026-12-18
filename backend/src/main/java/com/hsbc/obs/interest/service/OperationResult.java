package com.hsbc.obs.interest.service;

public record OperationResult<T>(T body, boolean duplicateReplay) {

    public static <T> OperationResult<T> created(T body) {
        return new OperationResult<>(body, false);
    }

    public static <T> OperationResult<T> replay(T body) {
        return new OperationResult<>(body, true);
    }
}
