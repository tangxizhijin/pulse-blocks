package dev.pulseblocks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class PulseBlocks implements ModInitializer {
    @Override
    public void onInitialize() {
        Block pickaxe = register("pickaxe_block", true);
        Block placer = register("place_block", false);
        var redstone = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                Identifier.withDefaultNamespace("redstone_blocks"));
        CreativeModeTabEvents.modifyOutputEvent(redstone).register(output ->
                output.insertAfter(Blocks.OBSERVER, pickaxe, placer));
    }

    private static Block register(String name, boolean breaks) {
        Identifier id = Identifier.fromNamespaceAndPath("pulseblocks", name);
        var blockKey = ResourceKey.create(Registries.BLOCK, id);
        var itemKey = ResourceKey.create(Registries.ITEM, id);
        var props = BlockBehaviour.Properties.ofFullCopy(Blocks.OBSERVER)
                .isRedstoneConductor((state, world, pos) -> true).setId(blockKey);
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, new PulseBlock(props, breaks));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block,
                new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }
}
