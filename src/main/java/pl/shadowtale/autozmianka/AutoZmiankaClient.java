package pl.shadowtale.autozmianka;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.shadowtale.autozmianka.gui.AutoZmiankaScreen;
import pl.shadowtale.autozmianka.gui.Panel;

public class AutoZmiankaClient implements ClientModInitializer {
    public static KeyBinding TOGGLE_KEY;

    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 24;

    @Override
    public void onInitializeClient() {
        Config.load();

        TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autozmianka.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.autozmianka"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (TOGGLE_KEY.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new AutoZmiankaScreen());
            }
            AutoRoller.tick(mc);
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> AutoRoller.onChat(message.getString()));

        // Panel AutoZmianki nakładany na serwerowe GUI (4 rzędy = 36 slotów)
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof GenericContainerScreen gcs) || gcs.getScreenHandler().getRows() != 4) return;

            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) ->
                    Panel.render(ctx, client.textRenderer, PANEL_X, PANEL_Y, mx, my));

            ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) ->
                    !(button == 0 && Panel.click(client, PANEL_X, PANEL_Y, mx, my)));

            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, mods) -> {
                if (TOGGLE_KEY.matchesKey(key, scancode)) {
                    AutoRoller.toggle(client);
                    return false;
                }
                return true;
            });
        });
    }
}
