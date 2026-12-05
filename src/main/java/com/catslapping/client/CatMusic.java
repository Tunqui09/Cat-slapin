package com.catslapping.client;

import com.catslapping.CatSlapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;

/**
 * The slapping song. It is played with a client-side sound instance that is not tied to any position,
 * so only the local player ever hears it (nothing is sent over the network).
 * It starts from 0 when the animal appears, loops seamlessly while it stays active and stops when it goes away.
 */
public final class CatMusic {
    private static final ResourceLocation SOUND_ID = CatSlapping.id("slapping_music");

    private static Track current;
    private static int ticks;
    private static int retryAt;

    private CatMusic() {
    }

    /** Called every client tick. */
    public static void update(Minecraft client, boolean wanted) {
        ticks++;
        SoundHandler sounds = client.getSoundHandler();
        if (!wanted) {
            stop(sounds);
            return;
        }
        if (current != null && sounds.isSoundPlaying(current)) {
            return;
        }
        // not playing: either it never started, or it died for some reason -> start again from 0
        if (ticks < retryAt) {
            return;
        }
        current = new Track(CatPreferences.volume() / 100.0F);
        sounds.playSound(current);
        retryAt = ticks + 10; // do not hammer the sound system if it refuses to play (e.g. volume 0)
    }

    public static void stop(SoundHandler sounds) {
        if (current != null) {
            sounds.stopSound(current);
            current = null;
        }
    }

    private static final class Track extends PositionedSound {
        Track(float volume) {
            super(SOUND_ID);
            this.volume = volume;
            this.pitch = 1.0F;
            this.repeat = true;          // streamed sounds loop seamlessly until stopped
            this.repeatDelay = 0;
            this.attenuationType = ISound.AttenuationType.NONE; // heard at the same level everywhere, only by us
        }
    }
}
