package com.whoneedsddd.dealingwithaggregates;

import java.util.List;

public interface ProductCategoryService {
    List<Category> retrieveCategories(List<String> productsCodes);
}
