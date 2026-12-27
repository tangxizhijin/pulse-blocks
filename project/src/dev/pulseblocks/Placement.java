package dev.pulseblocks;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;

final class Placement {
    private Placement() {}

    static void fire(ServerLevel level, BlockPos source, BlockPos target, Direction back) {
        AABB area = AABB.ofSize(Vec3.atCenterOf(source), 0.9999999, 0.9999999, 0.9999999);
        for (Container container : sources(level, source, area)) {
            // Snapshot slot order uses the rear direction, including on sided containers.
            int[] slots = container instanceof WorldlyContainer sided ? sided.getSlotsForFace(back)
                    : IntStream.range(0, container.getContainerSize()).toArray();
            for (int slot : slots) {
                ItemStack stack = container.getItem(slot);
                if (stack.isEmpty()) continue;
                // Keep the first occupied slot selected even when placement fails.
                if (tryPlace(level, target, back, stack)) {
                    container.removeItem(slot, 1);
                    container.setChanged();
                }
                return;
            }
        }

        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, area, EntitySelector.ENTITY_STILL_ALIVE);
        if (items.isEmpty()) return;
        ItemEntity item = items.getFirst();
        ItemStack stack = item.getItem();
        if (stack.isEmpty() || !tryPlace(level, target, back, stack)) return;
        if (stack.getCount() == 1) item.discard();
        else item.setItem(stack.copyWithCount(stack.getCount() - 1));
    }

    private static List<Container> sources(ServerLevel level, BlockPos pos, AABB area) {
        var state = level.getBlockState(pos);
        var block = state.getBlock();
        if (block instanceof WorldlyContainerHolder holder) {
            Container inventory = holder.getContainer(state, level, pos);
            if (inventory != null) return List.of(inventory);
        } else if (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof Container inventory) {
            if (inventory instanceof ChestBlockEntity && block instanceof ChestBlock chest) {
                Container combined = ChestBlock.getContainer(chest, state, level, pos, true);
                if (combined != null) return List.of(combined);
            } else {
                return List.of(inventory);
            }
        }
        return level.getEntities((Entity)null, area, EntitySelector.CONTAINER_ENTITY_SELECTOR).stream()
                .filter(Container.class::isInstance).map(Container.class::cast).toList();
    }

    private static boolean tryPlace(ServerLevel level, BlockPos target, Direction back, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem block)) return false;
        // Vanilla may consume the stack in the context. Only pass it a copy.
        var context = new MachineClick(level, target, back, stack.copyWithCount(1));
        return block.place(context).consumesAction();
    }

    private static final class MachineClick extends BlockPlaceContext {
        MachineClick(ServerLevel level, BlockPos target, Direction face, ItemStack stack) {
            super(level, null, InteractionHand.MAIN_HAND, stack,
                    new BlockHitResult(Vec3.atCenterOf(target), face, target, false));
            replaceClicked = level.getBlockState(target).canBeReplaced(this);
        }

        @Override public Direction getNearestLookingDirection() { return getClickedFace(); }
        @Override public Direction getNearestLookingVerticalDirection() {
            return getClickedFace() == Direction.UP ? Direction.UP : Direction.DOWN;
        }
        @Override public Direction[] getNearestLookingDirections() {
            // 23w13a_or_b repeated the clicked face in all five leading entries.
            Direction d = getClickedFace();
            return new Direction[]{d, d, d, d, d, d.getOpposite()};
        }
    }
}
