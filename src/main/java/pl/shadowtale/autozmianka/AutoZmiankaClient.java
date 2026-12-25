package pl.shadowtale.autozmianka;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AutoZmiankaClient implements ClientModInitializer {
    static KeyBinding open;

    private static String limitText() {
        return "Limit: " + (Data.save.limit == 0 ? "∞" : Data.save.limit);
    }

    private static void setLimit(int value) {
        Data.save.limit = Math.max(0, Math.min(9999, value));
        Data.store();
    }

    @Override
    public void onInitializeClient() {
        Data.load();
        open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "AutoZmianka: otwórz GUI", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "ShadowTale"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new ConfigScreen());
            AutoRoller.tick(client);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?> hs) || hs.getScreenHandler().slots.size() != 72) return;
            ButtonWidget button = ButtonWidget.builder(Text.literal("Start"), b -> {
                if (AutoRoller.running()) AutoRoller.stop(client, "Zatrzymano ręcznie");
                else AutoRoller.start(client);
            }).dimensions(w / 2 + 94, h / 2 - 50, 60, 20).build();
            Screens.getButtons(screen).add(button);

            // limit zmianek pod przyciskiem Start (0 = bez limitu)
            ButtonWidget info = ButtonWidget.builder(Text.literal(limitText()), b -> setLimit(0))
                    .dimensions(w / 2 + 94, h / 2 - 28, 60, 20).build();
            Screens.getButtons(screen).add(info);
            int[] steps = {-1, 1, -10, 10};
            for (int i = 0; i < steps.length; i++) {
                int step = steps[i];
                Screens.getButtons(screen).add(ButtonWidget.builder(
                        Text.literal((step > 0 ? "+" : "") + step),
                        b -> setLimit(Data.save.limit + step))
                        .dimensions(w / 2 + 94 + (i % 2) * 31, h / 2 - 6 + (i / 2) * 22, 29, 20).build());
            }
            ScreenEvents.afterTick(screen).register(s -> {
                button.setMessage(Text.literal(AutoRoller.running() ? "Stop" : "Start"));
                info.setMessage(Text.literal(limitText()));
            });
        });
    }
}
