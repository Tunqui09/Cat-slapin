package com.catslapping.client;

import net.minecraft.util.ResourceLocation;

/**
 * One selectable cat. Each look has two sprite sheets (front and back) that share the same layout:
 * {@value #COLUMNS} columns of {@value #CELL_W}x{@value #CELL_H} cells, one cell per animation frame.
 */
public final class CatLook {
    public static final int COLUMNS = 6;
    public static final int CELL_W = 320;
    public static final int CELL_H = 170;

    private final String id;
    private final String label;
    private final int frames;
    private final ResourceLocation front;
    private final ResourceLocation back;

    public CatLook(String id, String label, int frames, ResourceLocation front, ResourceLocation back) {
        this.id = id;
        this.label = label;
        this.frames = frames;
        this.front = front;
        this.back = back;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public int frames() {
        return frames;
    }

    public ResourceLocation front() {
        return front;
    }

    public ResourceLocation back() {
        return back;
    }

    public int rows() {
        return (frames + COLUMNS - 1) / COLUMNS;
    }

    /** Texture coordinates of one animation frame, as {u0, v0, u1, v1}. */
    public float[] uvOf(int frame) {
        float sheetW = COLUMNS * CELL_W;
        float sheetH = rows() * CELL_H;
        float u0 = (frame % COLUMNS) * CELL_W / sheetW;
        float v0 = (frame / COLUMNS) * CELL_H / sheetH;
        return new float[]{u0, v0, u0 + CELL_W / sheetW, v0 + CELL_H / sheetH};
    }
}
