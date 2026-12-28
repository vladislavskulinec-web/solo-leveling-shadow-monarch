package com.shadowmonarch.item;

import com.shadowmonarch.ShadowMonarchMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item SHADOW_CORE = register("shadow_core", new Item(new Item.Settings().maxCount(16)));
    public static final Item HUNTER_TOKEN = register("hunter_token", new Item(new Item.Settings().maxCount(1)));
    public static final Item SYSTEM_CRYSTAL = register("system_crystal", new Item(new Item.Settings().maxCount(16)));

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(ShadowMonarchMod.MOD_ID, name), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(SHADOW_CORE);
            entries.add(HUNTER_TOKEN);
            entries.add(SYSTEM_CRYSTAL);
        });
    }
    private ModItems() {}
}
