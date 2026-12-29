package dev.soldragon;

import net.minecraft.world.item.Item;

public interface OriginalFood {
    Item soldragon$original();
    void soldragon$gain(int hearts);
    int soldragon$gain();
}
