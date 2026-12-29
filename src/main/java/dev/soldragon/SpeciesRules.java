package dev.soldragon;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class SpeciesRules {
    private SpeciesRules() {}

    // Legacy profiles inherit Carrot's reward and milestone count. Extended profiles
    // store the actual cumulative bonus, including a partially paid last milestone.
    public record Rule(boolean dietOnly, List<Integer> thresholds, List<Integer> bonuses,
                       Map<String,Integer> weights) {
        public Rule {
            thresholds = List.copyOf(thresholds);
            bonuses = List.copyOf(bonuses);
            weights = Map.copyOf(weights);
        }
        public boolean legacy() { return bonuses.isEmpty(); }
        public boolean weighted() { return !weights.isEmpty(); }
        public int weight(String id) { return weights.getOrDefault(id, weights.getOrDefault("*", 1)); }
        public int achieved(int score) {
            int index = Collections.binarySearch(thresholds, score);
            return index < 0 ? -index - 1 : index + 1;
        }
        public int bonus(int achieved) {
            if (legacy()) return achieved * SOLCarrotConfig.getHeartsPerMilestone();
            return achieved == 0 ? 0 : bonuses.get(achieved - 1);
        }
        public int reward(int index) { return bonus(index + 1) - bonus(index); }
        public int maximum() { return bonus(thresholds.size()); }
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static ModConfigSpec.ConfigValue<List<? extends String>> rows(String name, String example) {
        return BUILDER.defineListAllowEmpty(name, List.<String>of(), () -> example,
                value -> value instanceof String);
    }
    static {
        BUILDER.comment("One row per species. Empty lists inherit Carrot Edition.",
                "species ID | diet or shared | thresholds | hearts per step | optional bonus cap",
                "Thresholds must increase. Give one whole-heart reward or one per threshold.",
                "Example: dragonsurvival:cave_dragon | diet | 2,5,9 | 1,2,4 | 6",
                "Legacy three-field rows inherit Carrot's reward and must match its milestone count.");
    }
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ROWS =
            rows("overrides", "dragonsurvival:cave_dragon | diet | 2,5,9 | 1,2,4 | 6");
    static {
        BUILDER.comment("Optional points per discovery. Applies only to a listed species.",
                "species ID | points | item IDs separated by commas. Use * for the default (normally 1).",
                "Example: dragonsurvival:cave_dragon | 3 | dragonsurvival:charged_coal");
    }
    private static final ModConfigSpec.ConfigValue<List<? extends String>> WEIGHTS =
            rows("weights", "dragonsurvival:cave_dragon | 3 | dragonsurvival:charged_coal");
    static final ModConfigSpec SPEC = BUILDER.build();

    private static volatile Map<ResourceLocation, Rule> rules = Map.of();
    static List<String> configuredRows() { return List.copyOf(ROWS.get()); }
    static List<String> configuredWeights() { return List.copyOf(WEIGHTS.get()); }

    static void apply(List<String> rows, List<String> weights) {
        rules = parse(rows, weights, message -> LogUtils.getLogger().warn("[Dragon Edition] {}", message));
        validateCounts();
    }

    static void validateCounts() {
        if (!SOLCarrotConfig.SERVER_SPEC.isLoaded()) return;
        int expected = SOLCarrotConfig.getMilestoneCount();
        rules.forEach((id, rule) -> {
            if (rule.legacy() && rule.thresholds().size() != expected)
                LogUtils.getLogger().warn("[Dragon Edition] Ignoring {} until its milestone count matches Carrot Edition ({})", id, expected);
        });
    }

    static Rule forSpecies(ResourceLocation id) {
        Rule rule = rules.get(id);
        if (rule == null || !SOLCarrotConfig.SERVER_SPEC.isLoaded()) return null;
        return !rule.legacy() || rule.thresholds().size() == SOLCarrotConfig.getMilestoneCount() ? rule : null;
    }

    private static ResourceLocation id(String key) {
        var id = ResourceLocation.tryParse(key);
        if (id == null || id.getPath().isEmpty() || !id.toString().equals(key))
            throw new IllegalArgumentException("Expected a namespaced ID: " + key);
        return id;
    }

    private static int number(String value, int min, int max) {
        int n = Integer.parseInt(value.trim());
        if (n < min || n > max) throw new IllegalArgumentException("Expected " + min + ".." + max);
        return n;
    }

    private static Rule profile(String[] parts, Map<String,Integer> weights) {
        if (parts.length < 3 || parts.length > 5)
            throw new IllegalArgumentException("Expected species | mode | thresholds [| rewards [| cap]]");
        boolean diet = switch (parts[1].trim()) {
            case "diet" -> true;
            case "shared" -> false;
            default -> throw new IllegalArgumentException("Expected diet or shared");
        };
        List<Integer> steps = new ArrayList<>();
        for (String token : parts[2].split(",", -1)) {
            int n = number(token, 1, Integer.MAX_VALUE);
            if (!steps.isEmpty() && n <= steps.getLast())
                throw new IllegalArgumentException("Thresholds must increase");
            steps.add(n);
        }
        if (parts.length == 3) return new Rule(diet, steps, List.of(), weights);
        var rewards = Arrays.stream(parts[3].split(",", -1)).map(s -> number(s, 1, 1000)).toList();
        if (rewards.size() != 1 && rewards.size() != steps.size())
            throw new IllegalArgumentException("Give one reward or one per threshold");
        int cap = parts.length == 5 ? number(parts[4], 1, 1000) : Integer.MAX_VALUE;
        List<Integer> totals = new ArrayList<>();
        int bonus = 0;
        for (int i = 0; i < steps.size() && bonus < cap; i++) {
            bonus = Math.min(cap, bonus + rewards.get(rewards.size() == 1 ? 0 : i));
            if (bonus > 1000) throw new IllegalArgumentException("Bonus exceeds 1000 hearts. Set a cap.");
            totals.add(bonus);
        }
        return new Rule(diet, steps.subList(0, totals.size()), totals, weights);
    }

    public static Map<ResourceLocation,Rule> parse(List<String> rows, List<String> weights, Consumer<String> warning) {
        Map<ResourceLocation,Map<String,Integer>> points = new HashMap<>();
        Set<ResourceLocation> invalid = new HashSet<>();
        for (String row : weights) {
            String[] parts = row.split("\\|", -1);
            ResourceLocation species = null;
            try {
                species = id(parts[0].trim());
                if (parts.length != 3) throw new IllegalArgumentException("Expected species | points | items");
                int value = number(parts[1], 0, 1000000);
                var items = points.computeIfAbsent(species, k -> new HashMap<>());
                for (String token : parts[2].split(",", -1)) {
                    String item = token.trim();
                    if (!item.equals("*")) id(item);
                    if (items.putIfAbsent(item, value) != null)
                        throw new IllegalArgumentException("Duplicate item " + item);
                }
            } catch (IllegalArgumentException ex) {
                if (species != null) invalid.add(species);
                warning.accept(ex.getMessage() + ". Ignoring weights and profile for " + row);
            }
        }
        Map<ResourceLocation,Rule> valid = new HashMap<>();
        Set<ResourceLocation> seen = new HashSet<>();
        for (String row : rows) {
            String[] parts = row.split("\\|", -1);
            try {
                var species = id(parts[0].trim());
                if (!seen.add(species)) {
                    valid.remove(species);
                    throw new IllegalArgumentException("Duplicate species");
                }
                if (!invalid.contains(species))
                    valid.put(species, profile(parts, points.getOrDefault(species, Map.of())));
            } catch (IllegalArgumentException ex) {
                warning.accept(ex.getMessage() + ". Ignoring " + row);
            }
        }
        points.keySet().stream().filter(key -> !seen.contains(key))
                .forEach(key -> warning.accept("Weights have no matching profile for " + key));
        return Map.copyOf(valid);
    }
}
