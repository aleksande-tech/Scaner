package pl.so1234.scanner;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Serwer nie wysyła zawartości postawionego shulkera, dopóki gracz go nie otworzy.
 * Klasa ocenia tylko shulkery otwarte ręcznie przez gracza.
 */
public final class ContentChecker {
    private final ScanManager scanner;
    private BlockPos clicked;
    private String block;
    private int timeout;
    private int syncId = -1;

    public ContentChecker(ScanManager scanner) {
        this.scanner = scanner;
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient()) {
                BlockPos pos = hit.getBlockPos();
                var state = world.getBlockState(pos);
                if (world.getRegistryKey() == World.NETHER && pos.getY() >= ScanManager.ROOF_Y
                        && state.getBlock() instanceof ShulkerBoxBlock) {
                    clicked = pos.toImmutable();
                    block = Registries.BLOCK.getId(state.getBlock()).toString();
                    timeout = 100; // 5 s na otwarcie okna
                    syncId = -1;
                }
            }
            return ActionResult.PASS;
        });
    }

    public void tick(MinecraftClient client) {
        if (client.player == null) { clicked = null; return; }
        if (clicked == null) return;
        if (client.player.currentScreenHandler instanceof ShulkerBoxScreenHandler handler) {
            if (syncId == -1) syncId = handler.syncId;
            if (handler.syncId != syncId) { clicked = null; return; }
            // revision 0 = zawartość jeszcze nie dotarła; nie zgaduj, że jest pusto.
            if (handler.getRevision() == 0) return;
            boolean empty = true;
            for (int i = 0; i < 27; i++) {
                if (handler.getSlot(i).hasStack()) { empty = false; break; }
            }
            scanner.rate(clicked, block, empty); // aktualizowane aż do zamknięcia okna
        } else if (syncId != -1 || --timeout <= 0) {
            clicked = null;
        }
    }
}
