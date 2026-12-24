package com.minephone;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Batería = 100 - daño. Se guarda en el objeto y la sincroniza el servidor. */
public class PhoneItem extends Item {
    public PhoneItem(Settings settings) { super(settings); }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient && stack.getDamage() < 99) MinePhone.opener.run();
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || !(entity instanceof PlayerEntity player)) return;
        ItemStack off = player.getOffHandStack();
        if (selected && off.isOf(Items.REDSTONE) && stack.getDamage() > 0 && world.getTime() % 20 == 0) {
            stack.setDamage(Math.max(0, stack.getDamage() - 10));
            off.decrement(1);
        } else if (world.getTime() % 600 == 0 && stack.getDamage() < 99) {
            stack.setDamage(stack.getDamage() + 1);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged;
    }
}
