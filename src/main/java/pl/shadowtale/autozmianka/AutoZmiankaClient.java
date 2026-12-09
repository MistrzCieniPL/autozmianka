package pl.shadowtale.autozmianka;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.shadowtale.autozmianka.gui.AutoZmiankaScreen;
import pl.shadowtale.autozmianka.gui.Panel;

public final class AutoZmiankaClient implements ClientModInitializer {
    public static KeyBinding TOGGLE_KEY;

    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 24;

    @Override
    public void onInitializeClient() {
        Config.load();

        // Rejestrowanie przez Fabric API sprawia, że bind pojawia się w
        // Ustawienia -> Sterowanie -> Przypisanie klawiszy.
        TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autozmianka.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.autozmianka"
        ));

        // K poza ekranami GUI otwiera konfigurator. W samym GUI serwera
        // obsługę K przejmuje osobny listener poniżej i uruchamia/zatrzymuje roll.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_KEY.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new AutoZmiankaScreen());
                }
            }
            AutoRoller.tick(client);
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
                AutoRoller.onChat(message.getString()));

        // Panel na serwerowym GUI skrzyniowym o 4 rzędach.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof GenericContainerScreen containerScreen)
                    || containerScreen.getScreenHandler().getRows() != 4) {
                return;
            }

            ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, tickDelta) ->
                    Panel.render(context, client.textRenderer, PANEL_X, PANEL_Y, mouseX, mouseY));

            ScreenMouseEvents.allowMouseClick(screen).register((current, mouseX, mouseY, button) ->
                    !(button == 0 && Panel.click(client, PANEL_X, PANEL_Y, mouseX, mouseY)));

            ScreenKeyboardEvents.allowKeyPress(screen).register((current, key, scanCode, modifiers) -> {
                if (TOGGLE_KEY.matchesKey(key, scanCode)) {
                    AutoRoller.toggle(client);
                    return false;
                }
                return true;
            });
        });
    }
}
