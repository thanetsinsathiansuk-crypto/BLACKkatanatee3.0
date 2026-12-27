package com.blackkatana.item;

import com.blackkatana.client.KatanaClientExtensions;
import com.blackkatana.server.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

public class KatanaItem extends Item {
    public static final int SHEATHED = 0, DRAWING = 1, DRAWN = 2;

    public KatanaItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    public static int state(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("State") : SHEATHED;
    }

    public static long stateStart(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getLong("Start") : 0;
    }

    public static void setState(ItemStack stack, int state, long gameTime) {
        stack.getOrCreateTag().putInt("State", state);
        stack.getOrCreateTag().putLong("Start", gameTime);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return true; // ไม่ใช้การตีแบบวานิลลา ดาเมจมาจากคลื่นดาบ
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // กันสถานะค้างถ้าออกเกมระหว่างชักดาบ
        if (!level.isClientSide && state(stack) == DRAWING && entity instanceof ServerPlayer p && !SkillManager.isDrawing(p))
        {
            setState(stack, SHEATHED, level.getGameTime());
            p.setNoGravity(false);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new KatanaClientExtensions());
    }
}
