package com.example.baseraider.modules;

import com.example.baseraider.BaseRaiderAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class SmartContainerLooter extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgFilter = settings.createGroup("Filter");

    public enum FilterMode {
        All,
        Whitelist,
        Blacklist
    }

    private final Setting<FilterMode> filterMode = sgFilter.add(new EnumSetting.Builder<FilterMode>()
        .name("filter-mode")
        .description("Chế độ lọc vật phẩm khi hút từ container.")
        .defaultValue(FilterMode.All)
        .build()
    );

    private final Setting<List<Item>> itemList = sgFilter.add(new ItemListSetting.Builder()
        .name("items")
        .description("Danh sách vật phẩm dùng cho Whitelist hoặc Blacklist.")
        .visible(() -> filterMode.get() != FilterMode.All)
        .build()
    );

    private final Setting<Boolean> alwaysLootShulkers = sgFilter.add(new BoolSetting.Builder()
        .name("always-loot-shulkers")
        .description("Luôn ưu tiên hút Shulker Box kể cả khi bật Blacklist.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> minDelay = sgGeneral.add(new IntSetting.Builder()
        .name("min-delay")
        .description("Delay tối thiểu giữa các lần click slot (ticks).")
        .defaultValue(2)
        .min(0)
        .sliderMax(20)
        .build()
    );

    private final Setting<Integer> maxDelay = sgGeneral.add(new IntSetting.Builder()
        .name("max-delay")
        .description("Delay tối đa giữa các lần click slot (ticks).")
        .defaultValue(5)
        .min(0)
        .sliderMax(20)
        .build()
    );

    private final Setting<Boolean> autoClose = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-close")
        .description("Tự đóng giao diện container khi hút xong hoặc đầy túi.")
        .defaultValue(true)
        .build()
    );

    private int cooldown = 0;

    public SmartContainerLooter() {
        super(BaseRaiderAddon.CATEGORY, "smart-container-looter", "Tự hút đồ rương/shulker an toàn, chạy được mọi server.");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.interactionManager == null) return;

        if (!(mc.currentScreen instanceof GenericContainerScreen || mc.currentScreen instanceof ShulkerBoxScreen)) {
            cooldown = 0;
            return;
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        ScreenHandler handler = mc.player.currentScreenHandler;
        int containerSlotCount = handler.slots.size() - 36;

        for (int slot = 0; slot < containerSlotCount; slot++) {
            ItemStack stack = handler.getSlot(slot).getStack();
            if (stack.isEmpty() || !shouldTake(stack)) continue;

            if (!hasRoomFor(stack)) {
                if (autoClose.get()) mc.player.closeHandledScreen();
                return;
            }

            mc.interactionManager.clickSlot(handler.syncId, slot, 0, SlotActionType.QUICK_MOVE, mc.player);
            cooldown = rollDelay();
            return;
        }

        if (autoClose.get()) {
            mc.player.closeHandledScreen();
        }
    }

    private boolean shouldTake(ItemStack stack) {
        boolean isShulker = stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock;
        if (alwaysLootShulkers.get() && isShulker) return true;

        return switch (filterMode.get()) {
            case All -> true;
            case Whitelist -> itemList.get().contains(stack.getItem());
            case Blacklist -> !itemList.get().contains(stack.getItem());
        };
    }

    private boolean hasRoomFor(ItemStack target) {
        if (mc.player == null) return false;
        for (int i = 0; i < 36; i++) {
            ItemStack inv = mc.player.getInventory().getStack(i);
            if (inv.isEmpty()) return true;
            if (ItemStack.areItemsAndComponentsEqual(inv, target) && inv.getCount() < inv.getMaxCount()) {
                return true;
            }
        }
        return false;
    }

    private int rollDelay() {
        int lo = minDelay.get();
        int hi = Math.max(lo, maxDelay.get());
        return lo == hi ? lo : ThreadLocalRandom.current().nextInt(lo, hi + 1);
    }
}
