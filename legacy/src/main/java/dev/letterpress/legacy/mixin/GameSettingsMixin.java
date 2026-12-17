package dev.letterpress.legacy.mixin;

import dev.letterpress.settingsui.game.SettingsMenu;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameSettings.class)
public abstract class GameSettingsMixin {
    @Shadow public KeyBinding[] keyBindings;

    @Inject(method = "loadOptions", at = @At("HEAD"))
    private void letterpress$addSharedKey(CallbackInfo ci) {
        keyBindings = SettingsMenu.withKey(keyBindings);
    }
}
