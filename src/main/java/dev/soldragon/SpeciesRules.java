package dev.soldragon;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.mojang.logging.LogUtils;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class SpeciesRules {
    private SpeciesRules() {}

    public record Rule(boolean dietOnly, List<Integer> thresholds) {
        public Rule { thresholds = List.copyOf(thresholds); }
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ROWS = BUILDER
            .comment("Optional species milestones. Leave empty to inherit Carrot Edition everywhere.",
                    "One string per species: registry_id | diet or shared | comma-separated food counts.",
                    "diet counts only foods in this species' diet. shared counts all normal foods plus species extras.",
                    "Use the same number of positive, ascending milestones as solcarrot-server.toml.",
                    "Example: [\"dragonsurvival:cave_dragon | diet | 2,4,6,8,10\", \"dragonsurvival:sea_dragon | shared | 3,6,9,12,15\"]")
            .defineListAllowEmpty("overrides", List.<String>of(), () -> "dragonsurvival:cave_dragon | diet | 2,4,6,8,10",
                    value -> value instanceof String);
    static final ModConfigSpec SPEC = BUILDER.build();

    private static volatile Map<ResourceLocation, Rule> rules = Map.of();
    static List<String> configuredRows() { return List.copyOf(ROWS.get()); }

    static void apply(List<String> rows) {
        rules = parse(rows, message -> LogUtils.getLogger().warn("[Dragon Edition] {}", message));
        validateCounts();
    }

    static void validateCounts() {
        if (!SOLCarrotConfig.SERVER_SPEC.isLoaded()) return;
        int expected = SOLCarrotConfig.getMilestoneCount();
        rules.forEach((id, rule) -> {
            if (rule.thresholds().size() != expected)
                LogUtils.getLogger().warn("[Dragon Edition] Ignoring {} until its milestone count matches Carrot Edition ({})", id, expected);
        });
    }

    static Rule forSpecies(ResourceLocation id) {
        Rule rule = rules.get(id);
        return rule != null && SOLCarrotConfig.SERVER_SPEC.isLoaded()
                && rule.thresholds().size() == SOLCarrotConfig.getMilestoneCount() ? rule : null;
    }

    public static Map<ResourceLocation, Rule> parse(List<String> rows, java.util.function.Consumer<String> warning) {
        Map<ResourceLocation, Rule> valid = new HashMap<>();
        Set<ResourceLocation> seen = new HashSet<>();
        for (String row : rows) {
            String[] parts = row.split("\\|", -1);
            String key = parts[0].trim();
            var id = ResourceLocation.tryParse(key);
            if (id == null || !id.toString().equals(key)) {
                warning.accept("Expected a namespaced species ID in " + row);
                continue;
            }
            if (!seen.add(id)) {
                valid.remove(id);
                warning.accept("Ignoring duplicate rules for " + id);
                continue;
            }
            try {
                if (parts.length != 3) throw new IllegalArgumentException("expected species | mode | thresholds");
                boolean diet = switch (parts[1].trim()) {
                    case "diet" -> true;
                    case "shared" -> false;
                    default -> throw new IllegalArgumentException("mode must be diet or shared");
                };
                List<Integer> steps = new ArrayList<>();
                int previous = 0;
                for (String token : parts[2].split(",", -1)) {
                    int n = Integer.parseInt(token.trim());
                    if (n <= previous) throw new IllegalArgumentException("thresholds must be positive and strictly increasing");
                    steps.add(n);
                    previous = n;
                }
                valid.put(id, new Rule(diet, steps));
            } catch (IllegalArgumentException ex) {
                warning.accept("Ignoring " + id + " (" + ex.getMessage() + ")");
            }
        }
        return Map.copyOf(valid);
    }
}
