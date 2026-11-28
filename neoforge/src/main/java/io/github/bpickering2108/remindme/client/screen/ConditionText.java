package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.GameIds;
import io.github.bpickering2108.remindme.core.model.Condition;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Short, readable descriptions of conditions for lists and summaries. */
final class ConditionText {

    private ConditionText() {
    }

    static Component describe(Condition condition) {
        return switch (condition) {
            case Condition.Inventory inventory -> Component.translatable("notetoself.condition.inventory.text",
                    Math.max(1, inventory.minCount()), GameIds.itemName(inventory.item()));
            case Condition.Dimension dimension -> Component.translatable("notetoself.condition.dimension.text",
                    dimension.dimension());
            case Condition.Biome biome -> Component.translatable("notetoself.condition.biome.text",
                    GameIds.biomeName(biome.biome()));
            case Condition.XpLevel xp -> Component.translatable("notetoself.condition.xp_level.text", xp.level());
            case Condition.Proximity near -> Component.translatable("notetoself.condition.proximity.text",
                    near.radius(), near.x(), near.y(), near.z(), near.dimension());
            case Condition.OnLogin onLogin -> Component.translatable("notetoself.condition.on_login.text");
            case Condition.Unknown unknown -> Component.translatable("notetoself.condition.unknown.text",
                    unknown.type().isEmpty() ? "?" : unknown.type());
        };
    }

    /** All conditions joined with "and". */
    static Component summary(List<Condition> conditions) {
        if (conditions.isEmpty()) {
            return Component.translatable("notetoself.reminders.no_conditions");
        }
        MutableComponent result = Component.empty();
        for (int i = 0; i < conditions.size(); i++) {
            if (i > 0) {
                result.append(Component.translatable("notetoself.condition.and"));
            }
            result.append(describe(conditions.get(i)));
        }
        return result;
    }
}
