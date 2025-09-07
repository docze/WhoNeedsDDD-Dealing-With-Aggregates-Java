package com.whoneedsddd.dealingwithaggregates;

import java.math.BigDecimal;

public record CartAddItemRequest(
        String productCode,
        BigDecimal price,
        String currency,
        int qty
) {
}
