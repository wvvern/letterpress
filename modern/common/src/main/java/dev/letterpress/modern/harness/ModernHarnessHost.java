package dev.letterpress.modern.harness;

import dev.letterpress.core.Keys;
import dev.letterpress.core.dev.Harness;
import dev.letterpress.core.dev.HarnessHost;
import dev.letterpress.core.dev.HarnessLog;
import dev.letterpress.settingsui.game.MenuScreen;
import dev.letterpress.settingsui.game.SettingsMenu;
import dev.letterpress.settingsui.harness.MenuGame;
import dev.letterpress.settingsui.harness.ModernMenuGame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;

public final class ModernHarnessHost implements HarnessHost {
    @Override
    public boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null;
    }

    @Override
    public boolean loading() {
        //? if >=26.2 {
        return Minecraft.getInstance().gui.overlay() != null;
        //?} else {
        /*return Minecraft.getInstance().getOverlay() != null;
        *///?}
    }

    @Override
    public void openWorld(String name) {
        HarnessWorlds.open(name);
    }

    @Override
    public void runCommand(String command) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            HarnessLog.fail("no singleplayer server");
            return;
        }
        //? if >=1.19 {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
        //?} else {
        /*server.execute(() -> server.getCommands().performCommand(server.createCommandSourceStack(), command));
        *///?}
    }

    @Override
    public void framePixels(Harness.FramePixels done) {
        HarnessShots.read(done);
    }

    @Override
    public void setHudVisible(boolean visible) {
        //? if >=26.2 {
        net.minecraft.client.gui.Hud hud = Minecraft.getInstance().gui.hud;
        if (hud.isHidden() == visible) hud.toggle();
        //?} else {
        /*Minecraft.getInstance().options.hideGui = !visible;
        *///?}
    }

    @Override
    public void closeScreen() {
        SettingsMenu.show(null);
    }

    @Override
    public void mouseButton(int guiX, int guiY, boolean down) {
        HarnessMouse.leftButton(guiX, guiY, down);
    }

    @Override
    public void key(Keys.Key key, boolean down, boolean ctrl) {
        HarnessKeyboard.key(key, down, ctrl);
    }

    @Override
    public boolean character(char c) {
        return HarnessKeyboard.character(c);
    }

    @Override
    public MenuGame menu() {
        return new ModernMenuGame((text, problem) -> HarnessLog.fail(text + " " + problem));
    }

    @Override
    public boolean settingsOpen() {
        return SettingsMenu.current() instanceof MenuScreen;
    }

    @Override
    public void quit() {
        exitWhenThisThreadEnds();
        Minecraft.getInstance().stop();
    }

    // The dev run of Architectury keeps two thread pools that are not daemons, so the JVM does not stop with the game thread.
    private static void exitWhenThisThreadEnds() {
        Thread game = Thread.currentThread();
        Thread exit = new Thread(() -> {
            try {
                game.join();
            } catch (InterruptedException e) {
                return;
            }
            System.exit(0);
        }, "letterpress-harness-exit");
        exit.setDaemon(true);
        exit.start();
    }

    @Override
    public void quiet() {
        HarnessOptions.quiet();
    }
}
