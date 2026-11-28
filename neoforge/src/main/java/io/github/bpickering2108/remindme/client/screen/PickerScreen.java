package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.GameIds;
import io.github.bpickering2108.remindme.client.Guard;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * A searchable list of IDs (items and tags, dimensions or biomes). Typing filters by ID or name;
 * Select or a double click returns the choice to the previous screen.
 */
final class PickerScreen extends Screen {

    /** Most rows shown at once, so a modpack with tens of thousands of items stays responsive. */
    static final int MAX_SHOWN = 500;
    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MAX_CONTENT_WIDTH = 320;
    private static final int SEARCH_Y = 22;
    private static final int LIST_TOP = 48;

    private final Screen parent;
    private final List<GameIds.Choice> choices;
    private final List<String> searchText;
    private final Consumer<String> onPick;
    private String query = "";
    private String selectedId;
    private int matches;

    private ChoiceList list;
    private Button selectButton;

    /**
     * @param current the ID chosen so far, selected if it is in the list
     * @param onPick  receives the chosen ID; the picker then returns to {@code parent}
     */
    PickerScreen(Screen parent, Component title, List<GameIds.Choice> choices, String current,
            Consumer<String> onPick) {
        super(title);
        this.parent = parent;
        this.choices = choices;
        this.onPick = onPick;
        this.selectedId = current;
        this.searchText = new ArrayList<>(choices.size());
        for (GameIds.Choice choice : choices) {
            searchText.add((choice.id() + " " + choice.label().getString()).toLowerCase(Locale.ROOT));
        }
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(MAX_CONTENT_WIDTH, width - 20);
        int left = (width - contentWidth) / 2;
        EditBox search = new EditBox(font, left, SEARCH_Y, contentWidth, BUTTON_HEIGHT,
                Component.translatable("remindme.picker.search"));
        search.setHint(Component.translatable("remindme.picker.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            refresh();
        });
        addRenderableWidget(search);

        int buttonsY = height - BUTTON_HEIGHT - GAP * 2;
        list = new ChoiceList(minecraft, this, width, Math.max(0, buttonsY - LIST_TOP - GAP * 3), LIST_TOP);
        addRenderableWidget(list);

        int buttonWidth = Math.max(40, Math.min(150, (contentWidth - GAP) / 2));
        int x = (width - 2 * buttonWidth - GAP) / 2;
        selectButton = addRenderableWidget(Button.builder(Component.translatable("remindme.picker.select"),
                b -> Guard.run("choosing an ID", this::pick)).bounds(x, buttonsY, buttonWidth, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(x + buttonWidth + GAP, buttonsY, buttonWidth, BUTTON_HEIGHT).build());
        setInitialFocus(search);
        refresh();
    }

    private void refresh() {
        String needle = query.strip().toLowerCase(Locale.ROOT);
        List<GameIds.Choice> shown = new ArrayList<>();
        matches = 0;
        for (int i = 0; i < choices.size(); i++) {
            if (needle.isEmpty() || searchText.get(i).contains(needle)) {
                matches++;
                if (shown.size() < MAX_SHOWN) {
                    shown.add(choices.get(i));
                }
            }
        }
        list.setChoices(shown, selectedId);
        updateButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, 8, -1);
            int infoY = height - BUTTON_HEIGHT - GAP * 2 - GAP - font.lineHeight;
            Component info = matches == 0 ? Component.translatable("remindme.picker.none")
                    : matches > MAX_SHOWN ? Component.translatable("remindme.picker.more", MAX_SHOWN, matches)
                    : Component.translatable("remindme.picker.count", matches);
            graphics.drawCenteredString(font, info, width / 2, infoY, 0xFFA0A0A0);
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing PickerScreen", e);
        }
    }

    void onSelectionChanged() {
        ChoiceList.Entry selected = list.getSelected();
        selectedId = selected == null ? null : selected.choice.id();
        updateButtons();
    }

    void pick() {
        if (selectedId == null) {
            return;
        }
        // Update the parent's draft first: returning to it rebuilds its widgets from that draft.
        onPick.accept(selectedId);
        minecraft.setScreen(parent);
    }

    private void updateButtons() {
        if (selectButton != null) {
            selectButton.active = list != null && list.getSelected() != null;
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
