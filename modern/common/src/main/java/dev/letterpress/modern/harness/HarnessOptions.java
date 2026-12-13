package dev.letterpress.modern.harness;

import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;

final class HarnessOptions {
    private HarnessOptions() {}

    static void quiet() {
        Options options = Minecraft.getInstance().options;
        //? if >=1.19.3 {
        net.minecraft.client.OptionInstance<Double> volume = options.getSoundSourceOptionInstance(SoundSource.MASTER);
        if (volume.get() != 0.0) volume.set(0.0);
        //?} else {
        /*if (options.getSoundSourceVolume(SoundSource.MASTER) != 0f) options.setSoundCategoryVolume(SoundSource.MASTER, 0f);
        *///?}
        //? if >=1.19 {
        if (options.narrator().get() != NarratorStatus.OFF) options.narrator().set(NarratorStatus.OFF);
        //?} else {
        /*options.narratorStatus = NarratorStatus.OFF;
        *///?}
        options.pauseOnLostFocus = false;
    }
}
