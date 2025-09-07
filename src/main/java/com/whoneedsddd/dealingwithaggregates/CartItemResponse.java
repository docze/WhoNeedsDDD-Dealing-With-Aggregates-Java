package com.whoneedsddd.dealingwithaggregates;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponse(
        UUID id,
        String productCode,
        BigDecimal price,
        String currency,
        int qty
) {
}
