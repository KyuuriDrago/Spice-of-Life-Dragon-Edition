package dev.soldragon;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.data_maps.DietEntryCache;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.tracking.FoodList;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Species-only history belongs to the same player attachment as the original list. */
public final class DragonFoods {
    public interface Access {
        DragonFoods soldragon$history();
    }

    public static DragonFoods of(FoodList list) {
        return ((Access)(Object)list).soldragon$history();
    }

    private static final String KEY = "soldragon:foods_v1";
    private final Map<String, Set<String>> history = new HashMap<>();
    private Holder<DragonSpecies> active;
    private boolean changed;
    private SpeciesRules.Rule rule;

    public SpeciesRules.Rule rule() { return rule; }
    public boolean dietOnly() { return rule != null && rule.dietOnly(); }

    public boolean includes(Item item) {
        return !dietOnly() || DietEntryCache.getDiet(active, item) != null;
    }

    public List<Item> catalog(List<Item> normal, boolean allowedOnly) {
        if (active == null) return normal;
        Set<Item> items = new LinkedHashSet<>();
        if (!dietOnly()) items.addAll(normal);
        for (var item : DietEntryCache.getDietItems(active)) {
            if (!allowedOnly || SOLCarrotConfig.isAllowed(item)) items.add(item);
        }
        return List.copyOf(items);
    }

    public void bind(Player player, FoodList list) {
        var state = DragonStateProvider.getData(player);
        var next = state.isDragon() ? state.species() : null;
        var nextRule = next == null ? null : SpeciesRules.forSpecies(next.getKey().location());
        if (next != active || nextRule != rule) {
            rule = nextRule;
            active = next;
            changed = true;
            list.invalidateProgressInfo();
        }
    }

    public boolean takeChange() {
        boolean result = changed;
        changed = false;
        return result;
    }

    private String species() {
        return active.getKey().location().toString();
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    // Only extend the list for foods missed by the normal nutrition check.
    // Off-diet fallback food properties are deliberately not a diet entry.
    public boolean extra(Item item) {
        if (active == null) return false;
        var food = DietEntryCache.getDiet(active, item);
        return food != null && food.nutrition() >= SOLCarrotConfig.getMinimumFoodValue()
                && !SOLCarrotConfig.isHearty(item) && SOLCarrotConfig.isAllowed(item);
    }

    public boolean record(Item item) {
        return history.computeIfAbsent(species(), k -> new HashSet<>()).add(id(item));
    }

    public boolean eaten(Item item) {
        return active != null && history.getOrDefault(species(), Set.of()).contains(id(item));
    }

    public int weight(Item item) {
        return rule == null || !rule.weighted() ? 1 : rule.weight(id(item));
    }

    public List<Item> discoveredExtras() {
        if (active == null) return List.of();
        List<Item> items = new ArrayList<>();
        for (String id : history.getOrDefault(species(), Set.of())) {
            var key = ResourceLocation.tryParse(id);
            if (key != null) BuiltInRegistries.ITEM.getOptional(key).filter(this::extra).ifPresent(items::add);
        }
        return items;
    }

    public List<Item> bookEntries() {
        if (active == null) return List.of();
        return DietEntryCache.getDietItems(active).stream().filter(this::extra)
                .sorted(Comparator.comparing(DragonFoods::id)).toList();
    }

    public void clear() {
        history.clear();
    }

    public void write(CompoundTag root) {
        if (history.isEmpty()) return;
        var bySpecies = new CompoundTag();
        history.forEach((species, items) -> {
            var list = new ListTag();
            items.stream().sorted().forEach(id -> list.add(StringTag.valueOf(id)));
            bySpecies.put(species, list);
        });
        root.put(KEY, bySpecies);
    }

    public void read(CompoundTag root) {
        clear();
        var bySpecies = root.getCompound(KEY);
        for (String species : bySpecies.getAllKeys()) {
            var list = bySpecies.getList(species, Tag.TAG_STRING);
            var items = new HashSet<String>();
            for (int i = 0; i < list.size(); i++) items.add(list.getString(i));
            history.put(species, items);
        }
    }
}
