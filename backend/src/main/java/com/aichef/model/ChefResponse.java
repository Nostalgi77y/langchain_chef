package com.aichef.model;

import java.util.List;

public record ChefResponse(List<Ingredient> ingredients, List<Recipe> recipes, String safetyNote,
                           List<KnowledgeSource> knowledgeSources) {
    public record Ingredient(String name, String freshness, String estimatedAmount, String observation) {}
    public record Recipe(String name, String description, Integer nutritionScore, Integer difficultyScore,
                         Integer totalScore, String cookingTime, String difficulty, List<String> ingredients,
                         List<String> steps, String recommendation, String imageUrl, String sourceUrl) {}
    public record KnowledgeSource(String fileName, String chunkId, String content, Double score) {}
}
