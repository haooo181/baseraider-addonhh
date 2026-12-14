package com.example.baseraider.modules;

import com.example.baseraider.BaseRaiderAddon;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

public class RaidWaypoints extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render");

    private final Setting<Boolean> saveDeathPos = sgGeneral.add(new BoolSetting.Builder()
        .name("save-death-pos")
        .description("Tự ghi nhận tọa độ khi nhân vật tử vong lúc đi raid.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> markCurrentPosOnActivate = sgGeneral.add(new BoolSetting.Builder()
        .name("mark-pos-on-toggle")
        .description("Khi bật/tắt module sẽ lưu tọa độ hiện tại làm điểm đánh dấu stash.")
        .defaultValue(false)
        .build()
    );

    private final Setting<SettingColor> markerColor = sgRender.add(new ColorSetting.Builder()
        .name("marker-color")
        .description("Màu khung đánh dấu tọa độ đã lưu.")
        .defaultValue(new SettingColor(0, 220, 255, 160))
        .build()
    );

    private final List<BlockPos> savedPositions = new ArrayList<>();
    private BlockPos lastDeathPos = null;

    public RaidWaypoints() {
        super(BaseRaiderAddon.CATEGORY, "raid-waypoints", "Lưu tọa độ base/stash và vị trí chết để quay lại raid.");
    }

    @Override
    public void onActivate() {
        if (markCurrentPosOnActivate.get() && mc.player != null) {
            BlockPos p = mc.player.getBlockPos();
            savedPositions.add(p);
            info("Đã lưu tọa độ stash: %d, %d, %d", p.getX(), p.getY(), p.getZ());
        }
    }

    @EventHandler
    private void onOpenScreen(OpenScreenEvent event) {
        if (saveDeathPos.get() && event.screen instanceof DeathScreen && mc.player != null) {
            lastDeathPos = mc.player.getBlockPos();
            info("Đã ghi nhận Death Pos: %d, %d, %d", lastDeathPos.getX(), lastDeathPos.getY(), lastDeathPos.getZ());
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        SettingColor outline = markerColor.get();
        SettingColor fill = new SettingColor(outline.r, outline.g, outline.b, Math.max(15, outline.a / 4));

        for (BlockPos pos : savedPositions) {
            event.renderer.box(new Box(pos), fill, outline, ShapeMode.Both, 0);
        }

        if (lastDeathPos != null) {
            SettingColor deathLine = new SettingColor(255, 60, 60, 180);
            SettingColor deathFill = new SettingColor(255, 60, 60, 45);
            event.renderer.box(new Box(lastDeathPos), deathFill, deathLine, ShapeMode.Both, 0);
        }
    }
}
