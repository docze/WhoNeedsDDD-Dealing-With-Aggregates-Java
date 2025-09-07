package com.whoneedsddd.dealingwithaggregates;

import java.util.List;

public interface CartProductsPolicyService {
    boolean checkPolicy(List<Category> categories);
}
