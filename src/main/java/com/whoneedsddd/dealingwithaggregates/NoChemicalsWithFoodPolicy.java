package com.whoneedsddd.dealingwithaggregates;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NoChemicalsWithFoodPolicy implements CartProductsPolicyService {

    @Override
    public boolean checkPolicy(List<Category> categories) {
        boolean hasFood = categories.stream().anyMatch(Category.FOOD::equals);
        boolean hasChemicals = categories.stream().anyMatch(Category.CHEMICALS::equals);
        return !(hasFood && hasChemicals);
    }
}
