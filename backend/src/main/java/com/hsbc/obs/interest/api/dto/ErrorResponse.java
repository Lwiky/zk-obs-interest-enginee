package com.hsbc.obs.interest.api.dto;

import java.util.List;

public record ErrorResponse(String code, String message, List<String> details) {
}
