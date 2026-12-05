package com.catslapping.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Draws the animated cat as two flat sprites (front and back) standing where the player stands. */
public final class CatSpriteRenderer {
    private static final float PLANE_WIDTH = 4.205273151397705F;
    private static final float PLANE_HEIGHT = 2.234179735183716F;
    /** Distance of each sprite from the middle, so front and back never overlap. */
    private static final float GAP = 0.006F;
    /** The sheets hold 30 frames per second and the game runs 20 ticks per second. */
    private static final float FRAMES_PER_TICK = 30.0F / 20.0F;

    private CatSpriteRenderer() {
    }

    /**
     * @param x,y,z where the player is, relative to the camera (what the entity renderer receives)
     * @return true if a cat was drawn, in which case the normal player model must not be drawn
     */
    public static boolean draw(EntityPlayer player, float partialTick, double x, double y, double z) {
        if (player.isSpectator() || player.isInvisible()) {
            return false;
        }
        float streak = PunchTracker.streakTicks(player, partialTick);
        if (streak < 0.0F) {
            return false;
        }
        CatLook look = CatWardrobe.lookFor(player);
        if (look == null) {
            return false;
        }

        float[] uv = look.uvOf((int) (streak * FRAMES_PER_TICK) % look.frames());
        float prev = player.prevRenderYawOffset;
        float bodyYaw = prev + partialTick * MathHelper.wrapAngleTo180_float(player.renderYawOffset - prev);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-bodyYaw, 0.0F, 1.0F, 0.0F);
        // the sprites are lit by the world's light map (the render manager already set it), not by the item light
        GlStateManager.disableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        float half = PLANE_WIDTH / 2.0F;
        // seen from the front
        plane(look.front(), -half, half, GAP, uv);
        // seen from behind: same plane, mirrored winding, own texture
        plane(look.back(), half, -half, -GAP, uv);

        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        return true;
    }

    private static void plane(ResourceLocation texture, float xLeft, float xRight, float z, float[] uv) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        // x, y, u, v for the four corners, bottom-left first
        buffer.pos(xLeft, 0.0D, z).tex(uv[0], uv[3]).endVertex();
        buffer.pos(xRight, 0.0D, z).tex(uv[2], uv[3]).endVertex();
        buffer.pos(xRight, PLANE_HEIGHT, z).tex(uv[2], uv[1]).endVertex();
        buffer.pos(xLeft, PLANE_HEIGHT, z).tex(uv[0], uv[1]).endVertex();
        tessellator.draw();
    }
}
