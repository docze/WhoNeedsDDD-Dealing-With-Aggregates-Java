package com.whoneedsddd.dealingwithaggregates;

public record Category(String name) {
    public static final Category FOOD = new Category("food");
    public static final Category CHEMICALS =  new Category("chemicals");
}
