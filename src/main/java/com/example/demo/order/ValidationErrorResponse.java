package com.example.demo.order;

import java.util.List;

public record ValidationErrorResponse(
        int status,
        String error,
        List<String> messages
) {
}