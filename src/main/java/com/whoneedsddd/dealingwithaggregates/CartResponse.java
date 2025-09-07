package com.whoneedsddd.dealingwithaggregates;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CartResponse(UUID id, OffsetDateTime createdAt, int numberOfItems, int version,
                           List<CartItemResponse> items) {
}
