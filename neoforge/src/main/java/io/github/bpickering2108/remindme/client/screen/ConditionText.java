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
            case Condition.Inventory inventory -> Component.translatable("remindme.condition.inventory.text",
                    Math.max(1, inventory.minCount()), GameIds.itemName(inventory.item()));
            case Condition.Dimension dimension -> Component.translatable("remindme.condition.dimension.text",
                    dimension.dimension());
            case Condition.Biome biome -> Component.translatable("remindme.condition.biome.text",
                    GameIds.biomeName(biome.biome()));
            case Condition.XpLevel xp -> Component.translatable("remindme.condition.xp_level.text", xp.level());
            case Condition.Proximity near -> Component.translatable("remindme.condition.proximity.text",
                    near.radius(), near.x(), near.y(), near.z(), near.dimension());
            case Condition.OnLogin onLogin -> Component.translatable("remindme.condition.on_login.text");
            case Condition.Unknown unknown -> Component.translatable("remindme.condition.unknown.text",
                    unknown.type().isEmpty() ? "?" : unknown.type());
        };
    }

    /** All conditions joined with "and". */
    static Component summary(List<Condition> conditions) {
        if (conditions.isEmpty()) {
            return Component.translatable("remindme.reminders.no_conditions");
        }
        MutableComponent result = Component.empty();
        for (int i = 0; i < conditions.size(); i++) {
            if (i > 0) {
                result.append(Component.translatable("remindme.condition.and"));
            }
            result.append(describe(conditions.get(i)));
        }
        return result;
    }
}
