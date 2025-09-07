package com.whoneedsddd.dealingwithaggregates;

import java.util.List;

public class OnlyFoodInErpAdapter implements ProductCategoryService {
    @Override
    public List<Category> retrieveCategories(List<String> productsCodes) {
        return List.of(Category.FOOD);
    }
}
