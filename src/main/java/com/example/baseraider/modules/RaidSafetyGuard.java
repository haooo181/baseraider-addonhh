package com.example.baseraider.modules;

import com.example.baseraider.BaseRaiderAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.List;

public class RaidSafetyGuard extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgAction = settings.createGroup("Escape Action");

    public enum EscapeMode {
        None,
        Command,
        Disconnect
    }

    private final Setting<Double> watchRadius = sgGeneral.add(new DoubleSetting.Builder()
        .name("detect-radius")
        .description("Bán kính phát hiện người chơi khác xung quanh (blocks).")
        .defaultValue(48.0)
        .min(4.0)
        .sliderMax(128.0)
        .build()
    );

    private final Setting<List<String>> trustedPlayers = sgGeneral.add(new StringListSetting.Builder()
        .name("trusted-players")
        .description("Danh sách tên đồng đội/người quen (bỏ qua không báo động).")
        .build()
    );

    private final Setting<Boolean> pauseAutomation = sgGeneral.add(new BoolSetting.Builder()
        .name("pause-looter-and-seller")
        .description("Tự tắt SmartContainerLooter và AutoBankOrSell khi phát hiện người lạ.")
        .defaultValue(true)
        .build()
    );

    private final Setting<EscapeMode> escapeMode = sgAction.add(new EnumSetting.Builder<EscapeMode>()
        .name("escape-mode")
        .description("Hành động khi có người lạ tiến vào vùng cảnh báo.")
        .defaultValue(EscapeMode.Command)
        .build()
    );

    private final Setting<String> escapeCommand = sgAction.add(new StringSetting.Builder()
        .name("escape-command")
        .description("Lệnh chạy trên mọi server (ví dụ: /home, /spawn, /hub).")
        .defaultValue("/home")
        .visible(() -> escapeMode.get() == EscapeMode.Command)
        .build()
    );

    private boolean triggered = false;

    public RaidSafetyGuard() {
        super(BaseRaiderAddon.CATEGORY, "raid-safety-guard", "Cảnh báo người chơi lạ khi raid và tự ngắt auto / thoát an toàn.");
    }

    @Override
    public void onActivate() {
        triggered = false;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null || triggered) return;

        double rSq = watchRadius.get() * watchRadius.get();
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player) continue;
            if (trustedPlayers.get().contains(other.getName().getString())) continue;

            if (mc.player.squaredDistanceTo(other) <= rSq) {
                triggered = true;
                double dist = Math.sqrt(mc.player.squaredDistanceTo(other));
                warning("CẢNH BÁO: Phát hiện %s cách %.1f blocks!", other.getName().getString(), dist);
                mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.5f, 0.6f);

                if (pauseAutomation.get()) {
                    Module looter = Modules.get().get(SmartContainerLooter.class);
                    if (looter != null && looter.isActive()) looter.toggle();

                    Module seller = Modules.get().get(AutoBankOrSell.class);
                    if (seller != null && seller.isActive()) seller.toggle();
                }

                if (escapeMode.get() == EscapeMode.Command) {
                    String cmd = escapeCommand.get().trim();
                    if (!cmd.isEmpty()) {
                        if (cmd.startsWith("/")) {
                            mc.player.networkHandler.sendChatCommand(cmd.substring(1));
                        } else {
                            mc.player.networkHandler.sendChatMessage(cmd);
                        }
                    }
                } else if (escapeMode.get() == EscapeMode.Disconnect && mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().onDisconnect(
                        new DisconnectS2CPacket(Text.literal("[BaseRaider] Player detected nearby (" + other.getName().getString() + ")"))
                    );
                }
                return;
            }
        }
    }
}
