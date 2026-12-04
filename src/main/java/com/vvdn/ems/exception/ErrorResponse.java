package com.vvdn.ems.exception;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timeStamp,
        int status,
        String error,
        String message,
        String path,
        Map<String,String> fieldErrors
) {
}
