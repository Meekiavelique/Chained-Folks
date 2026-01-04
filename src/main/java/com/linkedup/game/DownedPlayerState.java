package com.linkedup.game;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DownedPlayerState {
    public final UUID playerId;
    public final BlockPos deathPosition;
    public final ResourceKey<Level> deathDimension;
    public final long downedTime;
    public final long downedGameTime;
    public CorpseEntity corpse;
    public List<ItemStack> droppedItems;

    public DownedPlayerState(UUID playerId, BlockPos position, ResourceKey<Level> dimension, long downedGameTime) {
        this.playerId = playerId;
        this.deathPosition = position;
        this.deathDimension = dimension;
        this.downedTime = System.currentTimeMillis();
        this.downedGameTime = downedGameTime;
        this.droppedItems = new ArrayList<>();
    }

    public long getDownedDuration() {
        return System.currentTimeMillis() - downedTime;
    }

    public void storeInventory(Inventory inventory) {
        droppedItems.clear();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                droppedItems.add(stack.copy());
            }
        }
    }
}
