package com.example.baseraider.modules;

import com.example.baseraider.BaseRaiderAddon;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.entity.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StashScanner extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgFilters = settings.createGroup("Filters");
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Integer> minScore = sgGeneral.add(new IntSetting.Builder()
        .name("min-score")
        .description("Ngưỡng điểm tối thiểu để đánh dấu chunk là base/stash.")
        .defaultValue(10)
        .min(1)
        .sliderMax(100)
        .build()
    );

    private final Setting<Boolean> notifyChat = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-alert")
        .description("Thông báo khi phát hiện chunk nghi ngờ mới.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> scanExistingOnActivate = sgGeneral.add(new BoolSetting.Builder()
        .name("scan-loaded-chunks")
        .description("Quét ngay các chunk đang tải khi bật module.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> skipSparseChests = sgFilters.add(new BoolSetting.Builder()
        .name("skip-sparse-chests")
        .description("Bỏ qua chunk ít container và không có shulker (giảm báo giả dungeon/mineshaft).")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> trackHoppersAndFurnaces = sgFilters.add(new BoolSetting.Builder()
        .name("track-machines")
        .description("Tính điểm cho hopper, furnace, smoker, blast furnace, crafter.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> lineColor = sgRender.add(new ColorSetting.Builder()
        .name("box-color")
        .description("Màu khung ESP quanh chunk nghi ngờ.")
        .defaultValue(new SettingColor(255, 170, 0, 140))
        .build()
    );

    private final Map<ChunkPos, StashInfo> detected = new ConcurrentHashMap<>();

    public StashScanner() {
        super(BaseRaiderAddon.CATEGORY, "stash-scanner", "Quét base/stash đa server, tính điểm block entity và vẽ ESP.");
    }

    @Override
    public void onActivate() {
        detected.clear();
        if (scanExistingOnActivate.get() && mc.world != null && mc.player != null) {
            int radius = mc.options.getViewDistance().getValue();
            ChunkPos center = mc.player.getChunkPos();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    WorldChunk chunk = mc.world.getChunk(center.x + dx, center.z + dz);
                    if (chunk != null) analyze(chunk);
                }
            }
        }
    }

    @EventHandler
    private void onChunkData(ChunkDataEvent event) {
        analyze(event.chunk());
    }

    private void analyze(WorldChunk chunk) {
        int score = 0;
        int containers = 0;
        int shulkers = 0;
        int minY = 320;
        int maxY = -64;

        for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
            BlockPos pos = entry.getKey();
            BlockEntity be = entry.getValue();
            int pts = scoreFor(be);

            if (pts > 0) {
                score += pts;
                containers++;
                if (be instanceof ShulkerBoxBlockEntity) shulkers++;
                if (pos.getY() < minY) minY = pos.getY();
                if (pos.getY() > maxY) maxY = pos.getY();
            }
        }

        if (skipSparseChests.get() && shulkers == 0 && containers <= 2) return;

        if (score >= minScore.get()) {
            ChunkPos pos = chunk.getPos();
            boolean firstTime = !detected.containsKey(pos);
            detected.put(pos, new StashInfo(pos, score, containers, shulkers, minY, maxY));

            if (firstTime && notifyChat.get()) {
                info("Stash [%d, %d] (~%d, %d, %d) | Score: %d | Containers: %d | Shulkers: %d",
                    pos.x, pos.z, pos.getCenterX(), minY, pos.getCenterZ(), score, containers, shulkers);
            }
        }
    }

    private int scoreFor(BlockEntity be) {
        if (be instanceof ShulkerBoxBlockEntity) return 6;
        if (be instanceof BeaconBlockEntity) return 10;
        if (be instanceof EnderChestBlockEntity) return 5;
        if (be instanceof MobSpawnerBlockEntity) return 5;
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) return 2;
        if (trackHoppersAndFurnaces.get() && (
            be instanceof HopperBlockEntity ||
            be instanceof AbstractFurnaceBlockEntity ||
            be instanceof CrafterBlockEntity ||
            be instanceof BrewingStandBlockEntity
        )) {
            return 2;
        }
        return 0;
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (detected.isEmpty()) return;

        SettingColor outline = lineColor.get();
        SettingColor fill = new SettingColor(outline.r, outline.g, outline.b, Math.max(12, outline.a / 4));

        for (StashInfo info : detected.values()) {
            Box box = new Box(
                info.pos.getStartX(), info.minY, info.pos.getStartZ(),
                info.pos.getEndX() + 1, info.maxY + 1, info.pos.getEndZ() + 1
            );
            event.renderer.box(box, fill, outline, ShapeMode.Both, 0);
        }
    }

    private record StashInfo(ChunkPos pos, int score, int containers, int shulkers, int minY, int maxY) {}
}
