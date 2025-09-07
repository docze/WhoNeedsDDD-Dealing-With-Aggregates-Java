package com.whoneedsddd.dealingwithaggregates;

import java.util.UUID;

public record ChangeNumberOfItemRequest(UUID itemId, int qty) {
}
