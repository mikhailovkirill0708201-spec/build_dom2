package com.example.buildervillager;

import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;

/** Наполняет сундук в «Доме PRO». */
final class GearChest {
    private GearChest() {
    }

    private record Ench(RegistryKey<Enchantment> key, int level) {
    }

    static void fill(ServerWorld world, ChestBlockEntity chest) {
        Registry<Enchantment> registry = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        Ench protection = new Ench(Enchantments.PROTECTION, 4);
        Ench unbreaking = new Ench(Enchantments.UNBREAKING, 3);
        Ench mending = new Ench(Enchantments.MENDING, 1);

        chest.setStack(0, make(registry, Items.NETHERITE_HELMET, protection,
                new Ench(Enchantments.RESPIRATION, 3), new Ench(Enchantments.AQUA_AFFINITY, 1),
                unbreaking, mending));
        chest.setStack(1, make(registry, Items.NETHERITE_CHESTPLATE, protection, unbreaking, mending));
        chest.setStack(2, make(registry, Items.NETHERITE_LEGGINGS, protection,
                new Ench(Enchantments.SWIFT_SNEAK, 3), unbreaking, mending));
        chest.setStack(3, make(registry, Items.NETHERITE_BOOTS, protection,
                new Ench(Enchantments.FEATHER_FALLING, 4), new Ench(Enchantments.DEPTH_STRIDER, 3),
                unbreaking, mending));
        chest.setStack(4, make(registry, Items.NETHERITE_SWORD,
                new Ench(Enchantments.SHARPNESS, 5), new Ench(Enchantments.LOOTING, 3),
                new Ench(Enchantments.FIRE_ASPECT, 2), unbreaking, mending));
        chest.setStack(5, make(registry, Items.NETHERITE_PICKAXE,
                new Ench(Enchantments.EFFICIENCY, 5), new Ench(Enchantments.FORTUNE, 3),
                unbreaking, mending));
        chest.setStack(6, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 64));
        for (int slot = 7; slot <= 9; slot++) {
            chest.setStack(slot, new ItemStack(Items.TOTEM_OF_UNDYING));
        }
        chest.markDirty();
    }

    private static ItemStack make(Registry<Enchantment> registry, Item item, Ench... enchantments) {
        ItemStack stack = new ItemStack(item);
        for (Ench e : enchantments) {
            stack.addEnchantment(registry.getOrThrow(e.key()), e.level());
        }
        return stack;
    }
}
