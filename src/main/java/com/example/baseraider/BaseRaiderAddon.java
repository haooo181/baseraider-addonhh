package com.example.baseraider;

import com.example.baseraider.modules.*;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.item.Items;
import org.slf4j.Logger;

public class BaseRaiderAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("Base Raider", Items.CHEST.getDefaultStack());

    @Override
    public void onInitialize() {
        LOG.info("Initializing BaseRaider (1.21.11 Multi-Server)...");

        Modules.get().add(new StashScanner());
        Modules.get().add(new SmartContainerLooter());
        Modules.get().add(new AutoBankOrSell());
        Modules.get().add(new RaidSafetyGuard());
        Modules.get().add(new RaidWaypoints());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.example.baseraider";
    }
}
