package com.example.baseraider.modules;

import com.example.baseraider.BaseRaiderAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

public class AutoBankOrSell extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<String> sellCommand = sgGeneral.add(new StringSetting.Builder()
        .name("sell-command")
        .description("Lệnh bán đồ của server (vd: /sell all, /sell hand, /ah sell).")
        .defaultValue("/sell all")
        .build()
    );

    private final Setting<Integer> intervalSeconds = sgGeneral.add(new IntSetting.Builder()
        .name("interval-seconds")
        .description("Chu kỳ tự động chạy lệnh xử lý đồ (giây).")
        .defaultValue(30)
        .min(5)
        .sliderMax(600)
        .build()
    );

    private final Setting<Boolean> onlyWhenInvNearlyFull = sgGeneral.add(new BoolSetting.Builder()
        .name("only-when-inv-full")
        .description("Chỉ chạy khi túi đồ còn ít hoặc không còn slot trống.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> minFreeSlots = sgGeneral.add(new IntSetting.Builder()
        .name("min-free-slots")
        .description("Chạy khi số ô trống trong túi nhỏ hơn hoặc bằng giá trị này.")
        .defaultValue(2)
        .min(0)
        .sliderMax(36)
        .visible(onlyWhenInvNearlyFull::get)
        .build()
    );

    private int tickCounter = 0;

    public AutoBankOrSell() {
        super(BaseRaiderAddon.CATEGORY, "auto-bank-or-sell", "Tự động chạy lệnh bán/xử lý đồ theo cấu hình từng server.");
    }

    @Override
    public void onActivate() {
        tickCounter = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.player.networkHandler == null) return;

        tickCounter++;
        int targetTicks = intervalSeconds.get() * 20;
        if (tickCounter < targetTicks) return;
        tickCounter = 0;

        if (onlyWhenInvNearlyFull.get() && countFreeSlots() > minFreeSlots.get()) {
            return;
        }

        String raw = sellCommand.get().trim();
        if (raw.isEmpty()) return;

        if (raw.startsWith("/")) {
            mc.player.networkHandler.sendChatCommand(raw.substring(1));
        } else {
            mc.player.networkHandler.sendChatMessage(raw);
        }
    }

    private int countFreeSlots() {
        if (mc.player == null) return 0;
        int free = 0;
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).isEmpty()) free++;
        }
        return free;
    }
}
