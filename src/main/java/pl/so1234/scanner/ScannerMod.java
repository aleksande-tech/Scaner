package pl.so1234.scanner;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ScannerMod implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("so1234scanner");

    @Override
    public void onInitializeClient() {
        ScanManager scanner = new ScanManager();
        ContentChecker checker = new ContentChecker(scanner);
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.so1234scanner.open", GLFW.GLFW_KEY_K,
                KeyBinding.Category.create(Identifier.of("so1234scanner", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            scanner.tick(client);
            checker.tick(client);
            while (open.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ScannerScreen(scanner));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(scanner::stop));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> scanner.save());
    }
}
