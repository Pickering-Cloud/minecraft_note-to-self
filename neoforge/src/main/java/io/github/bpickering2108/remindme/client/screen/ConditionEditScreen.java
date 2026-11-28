package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.GameIds;
import io.github.bpickering2108.remindme.client.Guard;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.reminder.Ids;
import io.github.bpickering2108.remindme.core.reminder.Reminders;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Creates or edits one condition. The type button switches between condition types; each type
 * shows its own fields. Typed values are kept while switching types and while a picker is open.
 */
final class ConditionEditScreen extends Screen {

    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int ROW = BUTTON_HEIGHT + 16;
    private static final int MAX_CONTENT_WIDTH = 300;
    private static final int CHOOSE_WIDTH = 70;
    private static final int LABEL_COLOUR = 0xFFA0A0A0;
    private static final int MAX_COORDINATE = 30_000_000;
    private static final Predicate<String> DIGITS = text -> text.matches("\\d{0,7}");
    private static final Predicate<String> COORDINATE = text -> text.matches("-?\\d{0,8}");

    /** The kinds of condition the editor can make. */
    enum Type {
        INVENTORY, DIMENSION, BIOME, XP_LEVEL, PROXIMITY, ON_LOGIN;

        Component label() {
            return Component.translatable("notetoself.condition.type." + name().toLowerCase(Locale.ROOT));
        }
    }

    private record Label(Component text, int x, int y) {
    }

    private final Screen parent;
    private final Consumer<Condition> onDone;
    private final List<Label> labels = new ArrayList<>();
    private Type type = Type.INVENTORY;
    private String item = "";
    private String count = "1";
    private String dimension = "";
    private String biome = "";
    private String level = "30";
    private String nearDimension = "";
    private String x = "";
    private String y = "";
    private String z = "";
    private String radius = "16";
    private Button doneButton;
    private int previewY;

    /**
     * @param initial the condition to edit, or null to create one
     * @param onDone  receives the finished condition; the editor then returns to {@code parent}
     */
    ConditionEditScreen(Screen parent, Condition initial, Consumer<Condition> onDone) {
        super(Component.translatable(initial == null ? "notetoself.condition.add" : "notetoself.condition.edit"));
        this.parent = parent;
        this.onDone = onDone;
        load(initial);
    }

    private void load(Condition initial) {
        if (initial == null) {
            useCurrentPosition();
            return;
        }
        switch (initial) {
            case Condition.Inventory inventory -> {
                type = Type.INVENTORY;
                item = inventory.item();
                count = String.valueOf(Math.max(1, inventory.minCount()));
            }
            case Condition.Dimension d -> {
                type = Type.DIMENSION;
                dimension = d.dimension();
            }
            case Condition.Biome b -> {
                type = Type.BIOME;
                biome = b.biome();
            }
            case Condition.XpLevel xp -> {
                type = Type.XP_LEVEL;
                level = String.valueOf(xp.level());
            }
            case Condition.Proximity near -> {
                type = Type.PROXIMITY;
                nearDimension = near.dimension();
                x = String.valueOf(near.x());
                y = String.valueOf(near.y());
                z = String.valueOf(near.z());
                radius = String.valueOf(near.radius());
            }
            case Condition.OnLogin onLogin -> type = Type.ON_LOGIN;
            case Condition.Unknown unknown -> useCurrentPosition();
        }
    }

    @Override
    protected void init() {
        labels.clear();
        int contentWidth = Math.min(MAX_CONTENT_WIDTH, width - 20);
        int left = (width - contentWidth) / 2;
        int row = 26;
        addRenderableWidget(CycleButton.builder(Type::label)
                .withValues(Arrays.asList(Type.values()))
                .withInitialValue(type)
                .create(left, row, contentWidth, BUTTON_HEIGHT, Component.translatable("notetoself.condition.type"),
                        (button, value) -> {
                            type = value;
                            rebuildWidgets();
                        }));
        row += ROW + 4;
        row = switch (type) {
            case INVENTORY -> inventoryFields(left, row, contentWidth);
            case DIMENSION -> idField(left, row, contentWidth, "notetoself.condition.dimension", () -> dimension,
                    value -> dimension = value, GameIds::dimensions);
            case BIOME -> idField(left, row, contentWidth, "notetoself.condition.biome", () -> biome,
                    value -> biome = value, GameIds::biomes);
            case XP_LEVEL -> {
                field(left, row, 80, "notetoself.condition.level", level, value -> level = value, DIGITS);
                yield row + ROW;
            }
            case PROXIMITY -> proximityFields(left, row, contentWidth);
            case ON_LOGIN -> {
                labels.add(new Label(Component.translatable("notetoself.condition.on_login.help"), left, row));
                yield row + ROW;
            }
        };
        previewY = row;

        int buttonsY = height - BUTTON_HEIGHT - GAP * 2;
        int buttonWidth = Math.max(40, Math.min(150, (contentWidth - GAP) / 2));
        int buttonsX = (width - 2 * buttonWidth - GAP) / 2;
        doneButton = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE,
                b -> Guard.run("saving a condition", this::done))
                .bounds(buttonsX, buttonsY, buttonWidth, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(buttonsX + buttonWidth + GAP, buttonsY, buttonWidth, BUTTON_HEIGHT).build());
        validate();
    }

    private int inventoryFields(int left, int row, int contentWidth) {
        int next = idField(left, row, contentWidth, "notetoself.condition.item", () -> item, value -> item = value,
                GameIds::itemsAndTags);
        field(left, next, 80, "notetoself.condition.count", count, value -> count = value, DIGITS);
        return next + ROW;
    }

    private int proximityFields(int left, int row, int contentWidth) {
        int next = idField(left, row, contentWidth, "notetoself.condition.dimension", () -> nearDimension,
                value -> nearDimension = value, GameIds::dimensions);
        int third = (contentWidth - 2 * GAP) / 3;
        field(left, next, third, "notetoself.condition.x", x, value -> x = value, COORDINATE);
        field(left + third + GAP, next, third, "notetoself.condition.y", y, value -> y = value, COORDINATE);
        field(left + 2 * (third + GAP), next, third, "notetoself.condition.z", z, value -> z = value, COORDINATE);
        next += ROW;
        field(left, next, 80, "notetoself.condition.radius", radius, value -> radius = value, DIGITS);
        int buttonX = left + 80 + GAP;
        addRenderableWidget(Button.builder(Component.translatable("notetoself.condition.use_position"), b -> {
            useCurrentPosition();
            rebuildWidgets();
        }).bounds(buttonX, next, left + contentWidth - buttonX, BUTTON_HEIGHT).build());
        return next + ROW;
    }

    /** An ID box with a Choose button that opens a picker. Returns the next row. */
    private int idField(int left, int row, int contentWidth, String labelKey, Supplier<String> value,
            Consumer<String> setter, Supplier<List<GameIds.Choice>> choices) {
        field(left, row, contentWidth - CHOOSE_WIDTH - GAP, labelKey, value.get(), setter, text -> true);
        addRenderableWidget(Button.builder(Component.translatable("notetoself.condition.choose"),
                b -> Guard.run("opening a picker", () -> minecraft.setScreen(new PickerScreen(this,
                        Component.translatable(labelKey), choices.get(), value.get(), setter))))
                .bounds(left + contentWidth - CHOOSE_WIDTH, row, CHOOSE_WIDTH, BUTTON_HEIGHT).build());
        return row + ROW;
    }

    private void field(int left, int row, int fieldWidth, String labelKey, String value, Consumer<String> setter,
            Predicate<String> filter) {
        labels.add(new Label(Component.translatable(labelKey), left, row - 11));
        EditBox box = new EditBox(font, left, row, fieldWidth, BUTTON_HEIGHT, Component.translatable(labelKey));
        box.setMaxLength(256);
        box.setValue(value);
        box.setFilter(filter);
        box.setResponder(text -> {
            setter.accept(text);
            validate();
        });
        addRenderableWidget(box);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, 8, -1);
            for (Label label : labels) {
                graphics.drawString(font, label.text(), label.x(), label.y(), LABEL_COLOUR);
            }
            Condition condition = build();
            if (condition != null) {
                graphics.drawCenteredString(font, ConditionText.describe(condition), width / 2, previewY, 0xFF55FF55);
            }
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing ConditionEditScreen", e);
        }
    }

    private void validate() {
        if (doneButton != null) {
            doneButton.active = build() != null;
        }
    }

    private void done() {
        Condition condition = build();
        if (condition != null) {
            onDone.accept(condition);
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** The condition described by the fields, or null if a field is missing or invalid. */
    private Condition build() {
        return switch (type) {
            case INVENTORY -> {
                Integer amount = number(count, 1, Reminders.MAX_NUMBER);
                // Saved in full form, so "stick" is stored as "minecraft:stick".
                String id = Ids.full(item);
                boolean valid = id.startsWith("#") ? isId(id.substring(1)) : isId(id);
                yield valid && amount != null ? new Condition.Inventory(id, amount) : null;
            }
            case DIMENSION -> isId(Ids.full(dimension)) ? new Condition.Dimension(Ids.full(dimension)) : null;
            case BIOME -> isId(Ids.full(biome)) ? new Condition.Biome(Ids.full(biome)) : null;
            case XP_LEVEL -> {
                Integer value = number(level, 0, Reminders.MAX_NUMBER);
                yield value == null ? null : new Condition.XpLevel(value);
            }
            case PROXIMITY -> proximity();
            case ON_LOGIN -> new Condition.OnLogin();
        };
    }

    private Condition proximity() {
        Integer px = number(x, -MAX_COORDINATE, MAX_COORDINATE);
        Integer py = number(y, -MAX_COORDINATE, MAX_COORDINATE);
        Integer pz = number(z, -MAX_COORDINATE, MAX_COORDINATE);
        Integer r = number(radius, 1, Reminders.MAX_NUMBER);
        String id = Ids.full(nearDimension);
        if (px == null || py == null || pz == null || r == null || !isId(id)) {
            return null;
        }
        return new Condition.Proximity(id, px, py, pz, r);
    }

    private void useCurrentPosition() {
        // Also called from the constructor, before the screen's own minecraft field is set.
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.level == null) {
            return;
        }
        BlockPos position = game.player.blockPosition();
        nearDimension = game.level.dimension().location().toString();
        x = String.valueOf(position.getX());
        y = String.valueOf(position.getY());
        z = String.valueOf(position.getZ());
    }

    private static boolean isId(String id) {
        return !id.isEmpty() && ResourceLocation.tryParse(id) != null;
    }

    private static Integer number(String text, int min, int max) {
        try {
            long value = Long.parseLong(text.strip());
            return value < min || value > max ? null : (int) value;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
