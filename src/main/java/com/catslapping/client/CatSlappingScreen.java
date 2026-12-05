package com.catslapping.client;

import com.catslapping.client.CatPreferences.Trigger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * "Cat Slapping Options": a list of animals on the left and, on the right,
 * when the animal appears plus the music settings.
 */
public final class CatSlappingScreen extends GuiScreen {
    private static final int COLUMN_WIDTH = 150;
    private static final int COLUMN_GAP = 12;
    private static final int TOP = 40;
    private static final int BOTTOM_RESERVED = 34;

    private static final int ID_ANIMAL = 100;   // + index
    private static final int ID_TRIGGER = 200;  // + ordinal
    private static final int ID_MUSIC = 300;
    private static final int ID_VOLUME = 301;
    private static final int ID_RESET = 302;
    private static final int ID_DONE = 303;

    private final GuiScreen parent;
    private final List<String> animalIds = new ArrayList<String>();
    private final Map<Integer, String> tooltips = new HashMap<Integer, String>();
    private GuiButton musicButton;
    private VolumeSlider volumeSlider;
    private int leftX;
    private int rightX;

    public CatSlappingScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void initGui() {
        this.buttonList.clear();
        animalIds.clear();
        tooltips.clear();

        for (CatLook look : CatCatalog.all()) {
            animalIds.add(look.id());
        }
        animalIds.add(CatCatalog.NONE_ID);

        int totalWidth = COLUMN_WIDTH * 2 + COLUMN_GAP;
        leftX = (this.width - totalWidth) / 2;
        rightX = leftX + COLUMN_WIDTH + COLUMN_GAP;

        // rows shrink on small windows so everything still fits
        int available = this.height - TOP - BOTTOM_RESERVED;
        // the right column needs one row per trigger plus music button, volume slider and a small gap
        int rows = Math.max(animalIds.size(), Trigger.values().length + 3);
        int pitch = Math.max(14, Math.min(24, available / rows));
        int buttonHeight = pitch - 2;

        // left column: who do you want to be?
        for (int i = 0; i < animalIds.size(); i++) {
            this.buttonList.add(new GuiButton(ID_ANIMAL + i, leftX, TOP + i * pitch, COLUMN_WIDTH, buttonHeight,
                    animalLabel(i)));
        }

        // right column: when should it appear?
        int row = 0;
        for (Trigger trigger : Trigger.values()) {
            int id = ID_TRIGGER + trigger.ordinal();
            this.buttonList.add(new GuiButton(id, rightX, TOP + row * pitch, COLUMN_WIDTH, buttonHeight,
                    triggerLabel(trigger)));
            tooltips.put(id, I18n.format("catslapping.trigger." + trigger.key + ".tip"));
            row++;
        }

        // music
        row++; // small visual gap
        musicButton = new GuiButton(ID_MUSIC, rightX, TOP + row * pitch - pitch / 2, COLUMN_WIDTH, buttonHeight,
                musicLabel());
        this.buttonList.add(musicButton);
        tooltips.put(ID_MUSIC, I18n.format("catslapping.music.tip"));
        row++;
        volumeSlider = new VolumeSlider(ID_VOLUME, rightX, TOP + row * pitch - pitch / 2, COLUMN_WIDTH, buttonHeight);
        volumeSlider.enabled = CatPreferences.musicOn();
        this.buttonList.add(volumeSlider);

        // reset + done
        this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 100, this.height - 28, 95, 20,
                I18n.format("catslapping.reset")));
        tooltips.put(ID_RESET, I18n.format("catslapping.reset.tip"));
        this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 5, this.height - 28, 95, 20,
                I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        int id = button.id;
        if (id >= ID_ANIMAL && id < ID_ANIMAL + animalIds.size()) {
            CatPreferences.choose(animalIds.get(id - ID_ANIMAL));
        } else if (id >= ID_TRIGGER && id < ID_TRIGGER + Trigger.values().length) {
            Trigger trigger = Trigger.values()[id - ID_TRIGGER];
            CatPreferences.setTrigger(trigger, !CatPreferences.triggerOn(trigger));
        } else if (id == ID_MUSIC) {
            CatPreferences.setMusic(!CatPreferences.musicOn());
        } else if (id == ID_RESET) {
            CatPreferences.resetToDefaults();
        } else if (id == ID_DONE) {
            this.mc.displayGuiScreen(parent);
            return;
        } else {
            return; // the volume slider handles itself
        }
        refreshLabels();
    }

    private void refreshLabels() {
        for (Object o : this.buttonList) {
            GuiButton button = (GuiButton) o;
            int id = button.id;
            if (id >= ID_ANIMAL && id < ID_ANIMAL + animalIds.size()) {
                button.displayString = animalLabel(id - ID_ANIMAL);
            } else if (id >= ID_TRIGGER && id < ID_TRIGGER + Trigger.values().length) {
                button.displayString = triggerLabel(Trigger.values()[id - ID_TRIGGER]);
            }
        }
        musicButton.displayString = musicLabel();
        volumeSlider.sync();
        volumeSlider.enabled = CatPreferences.musicOn();
    }

    /** "Calico Cat" (the selected one is marked and highlighted). */
    private String animalLabel(int index) {
        String id = animalIds.get(index);
        String name;
        if (CatCatalog.NONE_ID.equals(id)) {
            name = I18n.format("catslapping.none");
        } else {
            CatLook look = CatCatalog.find(id);
            name = look != null ? CatCatalog.nameOf(look) : id;
        }
        if (id.equals(CatPreferences.chosenId())) {
            return EnumChatFormatting.YELLOW + "\u00bb " + name + " \u00ab";
        }
        return name;
    }

    private static String triggerLabel(Trigger t) {
        return onOff(I18n.format("catslapping.trigger." + t.key), CatPreferences.triggerOn(t));
    }

    private static String musicLabel() {
        return onOff(I18n.format("catslapping.music"), CatPreferences.musicOn());
    }

    private static String onOff(String label, boolean on) {
        String state = on
                ? EnumChatFormatting.GREEN + I18n.format("catslapping.on")
                : EnumChatFormatting.RED + I18n.format("catslapping.off");
        return label + ": " + state;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, I18n.format("catslapping.screen.title"), this.width / 2, 12, 0xFFFFFF);
        this.drawString(this.fontRendererObj, I18n.format("catslapping.screen.animals"), leftX, TOP - 12, 0xFFFFAA);
        this.drawString(this.fontRendererObj, I18n.format("catslapping.screen.triggers"), rightX, TOP - 12, 0xFFFFAA);
        super.drawScreen(mouseX, mouseY, partialTicks);

        // 1.8.9 buttons have no tooltips of their own: draw the one of the hovered button
        for (Object o : this.buttonList) {
            GuiButton button = (GuiButton) o;
            String tip = tooltips.get(button.id);
            if (tip != null && button.isMouseOver()) {
                this.drawHoveringText(this.fontRendererObj.listFormattedStringToWidth(tip, 200), mouseX, mouseY);
                GlStateManager.enableLighting();
                break;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) { // Esc goes back to the pause menu
            this.mc.displayGuiScreen(parent);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    /** 0-100 % slider for the music volume (1.8.9 has no slider widget for mods). */
    private static final class VolumeSlider extends GuiButton {
        private float value;
        private boolean dragging;

        VolumeSlider(int id, int x, int y, int width, int height) {
            super(id, x, y, width, height, "");
            this.value = CatPreferences.volume() / 100.0F;
            updateText();
        }

        /** Re-reads the saved volume (after a reset). */
        void sync() {
            this.value = CatPreferences.volume() / 100.0F;
            updateText();
        }

        private void updateText() {
            this.displayString = I18n.format("catslapping.volume") + ": " + Math.round(this.value * 100.0F) + "%";
        }

        private void setFromMouse(int mouseX) {
            float v = (float) (mouseX - (this.xPosition + 4)) / (float) (this.width - 8);
            this.value = Math.max(0.0F, Math.min(1.0F, v));
            CatPreferences.setVolume(Math.round(this.value * 100.0F));
            updateText();
        }

        @Override
        protected int getHoverState(boolean mouseOver) {
            return 0;
        }

        @Override
        protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
            if (!this.visible) {
                return;
            }
            if (this.dragging) {
                setFromMouse(mouseX);
            }
            mc.getTextureManager().bindTexture(buttonTextures);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            int handleX = this.xPosition + (int) (this.value * (this.width - 8));
            this.drawTexturedModalRect(handleX, this.yPosition, 0, 66, 4, 20);
            this.drawTexturedModalRect(handleX + 4, this.yPosition, 196, 66, 4, 20);
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (super.mousePressed(mc, mouseX, mouseY)) {
                setFromMouse(mouseX);
                this.dragging = true;
                return true;
            }
            return false;
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            this.dragging = false;
        }
    }
}
