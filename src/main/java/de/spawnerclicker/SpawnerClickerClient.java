package de.spawnerclicker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Spawner Clicker
 * 1. Sucht den nächsten Skeleton-Spawner in Reichweite und rechtsklickt ihn.
 * 2. Solange das Spawner-Menü offen ist, wird im eingestellten Abstand der Dropper angeklickt.
 * K = an/aus, O = Einstellungsmenü (beides in der Steuerung änderbar).
 */
public class SpawnerClickerClient implements ClientModInitializer {

    /** Wartezeit, bevor der Spawner erneut geöffnet wird (1 Sekunde) */
    private static final int REOPEN_COOLDOWN_TICKS = 20;

    private static KeyBinding toggleKey;
    private static KeyBinding menuKey;

    private static int dropperTimer = 0;
    private static int reopenCooldown = 0;
    private static BlockPos lastSpawner = null;
    /** Spawner, die sich beim Öffnen als "kein Skeleton" herausgestellt haben */
    private static final Set<BlockPos> skipped = new HashSet<>();

    public static void resetState() {
        dropperTimer = 0;
        reopenCooldown = 0;
        skipped.clear();
    }

    @Override
    public void onInitializeClient() {
        SpawnerClickerConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("spawnerclicker", "main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.spawnerclicker.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.spawnerclicker.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, category));

        ClientTickEvents.END_CLIENT_TICK.register(SpawnerClickerClient::onTick);
    }

    private static void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) return;

        SpawnerClickerConfig cfg = SpawnerClickerConfig.get();

        while (menuKey.wasPressed()) {
            client.setScreen(new SpawnerClickerScreen(client.currentScreen));
            return;
        }

        while (toggleKey.wasPressed()) {
            cfg.enabled = !cfg.enabled;
            SpawnerClickerConfig.save();
            resetState();
            player.sendMessage(Text.literal("Spawner Clicker: " + (cfg.enabled ? "AN" : "AUS")
                            + " (alle " + SpawnerClickerConfig.format(cfg.intervalSeconds) + ")")
                    .formatted(cfg.enabled ? Formatting.GREEN : Formatting.RED), true);
        }

        if (!cfg.enabled) return;

        // --- Spawner-Menü ist offen ---
        if (client.currentScreen instanceof GenericContainerScreen screen) {
            String title = normalize(screen.getTitle().getString());
            if (!title.contains("spawner")) return; // anderes Menü, nichts tun

            if (!title.contains("skeleton")) {
                if (lastSpawner != null) skipped.add(lastSpawner);
                player.closeHandledScreen();
                reopenCooldown = REOPEN_COOLDOWN_TICKS;
                return;
            }

            int interval = cfg.intervalTicks();
            dropperTimer++;

            // Bei langen Intervallen Countdown in der Aktionsleiste anzeigen
            if (interval > 100 && dropperTimer % 20 == 0) {
                int left = (interval - dropperTimer) / 20;
                player.sendMessage(Text.literal("Nächster Dropper-Klick in "
                        + SpawnerClickerConfig.format(Math.max(0, left))).formatted(Formatting.GRAY), true);
            }

            if (dropperTimer >= interval) {
                dropperTimer = 0;
                clickDropper(client, screen.getScreenHandler());
            }
            return;
        }

        // Irgendein anderes Fenster (Chat, Inventar, Pause, Einstellungen ...) -> nicht stören
        if (client.currentScreen != null) return;

        // --- Kein Menü offen -> Spawner öffnen ---
        if (reopenCooldown > 0) {
            reopenCooldown--;
            return;
        }

        BlockPos spawner = findNearestSkeletonSpawner(client);
        if (spawner == null) {
            player.sendMessage(Text.literal("Kein Skeleton-Spawner in Reichweite").formatted(Formatting.YELLOW), true);
            reopenCooldown = REOPEN_COOLDOWN_TICKS * 2;
            return;
        }

        lastSpawner = spawner;
        dropperTimer = 0;
        rightClickBlock(client, spawner);
        reopenCooldown = REOPEN_COOLDOWN_TICKS;
    }

    /** Klickt den Dropper-Slot im oberen (Spawner-)Bereich des Menüs. */
    private static void clickDropper(MinecraftClient client, GenericContainerScreenHandler handler) {
        int topSlots = handler.getRows() * 9;
        for (int i = 0; i < topSlots && i < handler.slots.size(); i++) {
            Slot slot = handler.slots.get(i);
            if (slot.getStack().isOf(Items.DROPPER)) {
                client.interactionManager.clickSlot(handler.syncId, slot.id, 0, SlotActionType.PICKUP, client.player);
                return;
            }
        }
    }

    /** Sucht den nächsten Spawner in Reichweite. Bekannte Skeleton-Spawner werden bevorzugt. */
    private static BlockPos findNearestSkeletonSpawner(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        World world = client.world;
        Vec3d eyes = player.getEyePos();
        double reach = player.getBlockInteractionRange();
        int r = (int) Math.ceil(reach);
        BlockPos center = player.getBlockPos();

        BlockPos bestSkeleton = null, bestUnknown = null;
        double bestSkeletonDist = Double.MAX_VALUE, bestUnknownDist = Double.MAX_VALUE;

        for (BlockPos p : BlockPos.iterate(center.add(-r, -r, -r), center.add(r, r + 1, r))) {
            if (!world.getBlockState(p).isOf(Blocks.SPAWNER)) continue;
            if (skipped.contains(p)) continue;

            double dist = eyes.squaredDistanceTo(Vec3d.ofCenter(p));
            if (dist > reach * reach) continue;

            Boolean skeleton = isSkeletonSpawner(world, p);
            if (Boolean.FALSE.equals(skeleton)) continue;

            if (Boolean.TRUE.equals(skeleton)) {
                if (dist < bestSkeletonDist) { bestSkeletonDist = dist; bestSkeleton = p.toImmutable(); }
            } else {
                if (dist < bestUnknownDist) { bestUnknownDist = dist; bestUnknown = p.toImmutable(); }
            }
        }
        return bestSkeleton != null ? bestSkeleton : bestUnknown;
    }

    /** true = Skeleton, false = anderer Mob, null = unbekannt (Server schickt keine Daten). */
    private static Boolean isSkeletonSpawner(World world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof MobSpawnerBlockEntity spawner)) return null;
        try {
            Entity e = spawner.getLogic().getRenderedEntity(world, pos);
            if (e == null) return null;
            return e.getType() == EntityType.SKELETON;
        } catch (Exception ex) {
            return null;
        }
    }

    private static void rightClickBlock(MinecraftClient client, BlockPos pos) {
        ClientPlayerEntity player = client.player;
        Vec3d hitVec = Vec3d.ofCenter(pos);
        Vec3d eyes = player.getEyePos();
        Direction side = Direction.getFacing(eyes.x - hitVec.x, eyes.y - hitVec.y, eyes.z - hitVec.z);
        BlockHitResult hit = new BlockHitResult(hitVec, side, pos, false);
        client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
        player.swingHand(Hand.MAIN_HAND);
    }

    /** Wandelt Kapitälchen (ꜱᴋᴇʟᴇᴛᴏɴ) in normale Buchstaben um, damit der Titel erkannt wird. */
    private static String normalize(String s) {
        String from = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
        String to   = "abcdefghijklmnopqrstuvwyz";
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            int i = from.indexOf(c);
            sb.append(i >= 0 ? to.charAt(i) : c);
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }
}
