package dev.soldragon;

/** Access the player-specific state of Carrot Edition's package-private FoodData. */
public interface BookContext {
    DragonFoods soldragon$foods();
    Score soldragon$score();
}
