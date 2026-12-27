package test;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.*;
import net.minecraft.tags.BlockTags;
import java.util.*;

public class PulseTest implements ModInitializer {
    static Identifier id(String s){return Identifier.fromNamespaceAndPath("pulseblocks",s);}
    public void onInitialize(){
        Registry.register(BuiltInRegistries.TEST_FUNCTION,Identifier.parse("pulsetest:mechanics"), PulseTest::check);
    }
    static BlockState facing(Block b, Direction d){return b.defaultBlockState().setValue(DirectionalBlock.FACING,d);}
    static void set(ServerLevel l,BlockPos p,Block b){l.setBlockAndUpdate(p,b.defaultBlockState());}
    static void power(ServerLevel l,BlockPos p){set(l,p.north(),Blocks.REDSTONE_BLOCK);}
    static void craft(GameTestHelper h, Item top,Item mid,Item bottom,String want){
        var l=h.getLevel();
        List<ItemStack> grid=new ArrayList<>();
        for(Item i:new Item[]{top,mid,bottom}){
            grid.add(new ItemStack(Items.COBBLESTONE));
            grid.add(i==null?ItemStack.EMPTY:new ItemStack(i));
            grid.add(new ItemStack(Items.COBBLESTONE));
        }
        var hit=l.recipeAccess().getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,3,grid),l);
        h.assertTrue(want==null?hit.isEmpty():hit.isPresent() && hit.get().id().identifier().equals(id(want)),"recipe "+top+" -> "+hit);
    }
    static Container supply(ServerLevel l, BlockPos p,Item type){
        set(l,p.west(),Blocks.BARREL);
        Container c=(Container)l.getBlockEntity(p.west());
        c.setItem(2,new ItemStack(type,3));
        return c;
    }
    static void endRing(ServerLevel l, BlockPos center) {
        for (var side : List.of(Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST)) {
            var frame = Blocks.END_PORTAL_FRAME.defaultBlockState()
                    .setValue(EndPortalFrameBlock.FACING,side.getOpposite())
                    .setValue(EndPortalFrameBlock.HAS_EYE,true);
            for (int i=-1; i<=1; i++)
                l.setBlockAndUpdate(center.relative(side,2).relative(side.getClockWise(),i),frame);
        }
        for (int x=-1; x<=1; x++) for (int z=-1; z<=1; z++)
            set(l,center.offset(x,0,z),Blocks.END_PORTAL);
    }
    static void checkSpecialTargets(GameTestHelper h, Block pick, BlockPos origin) {
        var l = h.getLevel();
        var nether = origin.above(5);
        var end = origin.above(11);
        var gateway = origin.above(17);
        var frame = origin.above(23);
        var barrier = origin.above(28);
        set(l,origin,Blocks.BEDROCK);
        set(l,barrier,Blocks.BARRIER);
        for (int x=-1; x<=2; x++) for (int y=-2; y<=2; y++)
            if (x==-1 || x==2 || Math.abs(y)==2)
                set(l,nether.offset(x,y,0),Blocks.OBSIDIAN);
        PortalShape.findEmptyPortalShape(l,nether,Direction.Axis.X).orElseThrow().createPortalBlocks(l);
        endRing(l,end);
        endRing(l,frame);
        for (var cap : List.of(gateway.above(),gateway.below())) {
            set(l,cap,Blocks.BEDROCK);
            for (var side : List.of(Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST))
                set(l,cap.relative(side),Blocks.BEDROCK);
        }
        set(l,gateway.above(2),Blocks.BEDROCK);
        set(l,gateway.below(2),Blocks.BEDROCK);
        set(l,gateway,Blocks.END_GATEWAY);
        var targets = new LinkedHashMap<BlockPos,Block>();
        targets.put(origin,Blocks.BEDROCK);
        targets.put(nether,Blocks.NETHER_PORTAL);
        targets.put(end,Blocks.END_PORTAL);
        targets.put(gateway,Blocks.END_GATEWAY);
        targets.put(frame.north(2),Blocks.END_PORTAL_FRAME);
        targets.put(barrier,Blocks.BARRIER);
        var machines = new LinkedHashMap<BlockPos,BlockPos>();
        targets.forEach((pos,block)->{
            var front = block==Blocks.END_PORTAL || block==Blocks.END_PORTAL_FRAME ? Direction.DOWN : Direction.SOUTH;
            var machine = pos.relative(front.getOpposite());
            machines.put(pos,machine);
            l.setBlockAndUpdate(machine,facing(pick,front));
        });
        h.runAfterDelay(4,()->{
            h.assertTrue(PortalShape.findAnyShape(l,nether,Direction.Axis.X).isComplete(),"invalid Nether portal");
            for (var center : List.of(end,frame)) {
                h.assertTrue(EndPortalFrameBlock.getOrCreatePortalShape().find(l,center.north(2).west(2))!=null,"invalid ring");
                for (int x=-1; x<=1; x++) for (int z=-1; z<=1; z++)
                    h.assertTrue(l.getBlockEntity(center.offset(x,0,z)) instanceof TheEndPortalBlockEntity,"missing End portal");
            }
            h.assertTrue(l.getBlockEntity(gateway) instanceof TheEndGatewayBlockEntity,"missing gateway");
            targets.forEach((pos,block)->{
                var machine=machines.get(pos);
                power(l,machine);
                h.assertTrue(l.getBlockState(machine).getValue(BlockStateProperties.TRIGGERED),"not powered "+block);
                h.assertTrue(l.getBlockState(pos).getBlock()==block,"missing before scheduled tick "+block);
            });
            h.runAfterDelay(1,()->{
                targets.forEach((pos,block)->{
                    h.assertTrue(l.getBlockState(pos).isAir() && l.getBlockEntity(pos)==null,"failed to break "+block);
                    System.out.println("PASS one pulse removed "+block);
                });
                h.assertTrue(l.getBlockState(nether.west()).getBlock()==Blocks.OBSIDIAN,"obsidian frame disturbed");
                h.assertTrue(l.getBlockState(end.north(2)).getBlock()==Blocks.END_PORTAL_FRAME,"End frame disturbed");
                h.assertTrue(l.getBlockState(gateway.above()).getBlock()==Blocks.BEDROCK,"gateway cap disturbed");
            });
        });
    }
    static void check(GameTestHelper h){
        var l=h.getLevel();
        var pick=BuiltInRegistries.BLOCK.getValue(id("pickaxe_block"));
        var place=BuiltInRegistries.BLOCK.getValue(id("place_block"));
        CreativeModeTabs.tryRebuildTabContents(l.enabledFeatures(),true,l.registryAccess());
        var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("minecraft:redstone_blocks"));
        for(Block b:List.of(pick,place)){
            h.assertTrue(tab.contains(new ItemStack(b)),"creative "+b);
            var drops=Block.getDrops(b.defaultBlockState(),l,h.absolutePos(BlockPos.ZERO),null);
            h.assertTrue(drops.size()==1 && drops.getFirst().getItem()==b.asItem(),"loot "+b+" "+drops);
            h.assertTrue(b.asItem() instanceof BlockItem, "item registered "+b);
            h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),"pickaxe tag "+b);
            h.assertTrue(b.getStateDefinition().getPossibleStates().size()==12,"states "+b);
        }
        craft(h,Items.DIAMOND_PICKAXE,null,Items.REDSTONE,"pickaxe_block");
        craft(h,Items.STONE_PICKAXE,null,Items.REDSTONE,null);
        craft(h,Items.HOPPER,Items.REDSTONE,Items.BOW,"place_block");
        System.out.println("PASS registration, pickaxe tags and recipes");
        BlockPos a=h.absolutePos(new BlockPos(2,5,2));
        checkSpecialTargets(h,pick,a.offset(1,60,1));
        var directions=new LinkedHashMap<BlockPos,Direction>();
        for(Direction dir:Direction.values()){
            var p=a.offset(0,28+5*dir.ordinal(),0);
            directions.put(p,dir);
            var q=p.east(3);
            l.setBlockAndUpdate(p,facing(pick,dir));
            l.setBlockAndUpdate(q,facing(place,dir));
            set(l,p.relative(dir),Blocks.BEDROCK);
            var source=q.relative(dir.getOpposite());
            set(l,source,Blocks.BARREL);
            ((Container)l.getBlockEntity(source)).setItem(0,new ItemStack(Items.OBSERVER));
        }
        BlockPos b=a.above(3),c=b.above(3),d=c.above(3),e=d.above(3),f=e.above(3),g=f.above(4),k=g.above(4);
        for(var p:List.of(a,b,c))l.setBlockAndUpdate(p,facing(pick,Direction.EAST));
        set(l,a.east(),Blocks.BEDROCK);
        set(l,b.east(),Blocks.OBSIDIAN);
        // Extend a real piston towards the pickaxe.
        l.setBlockAndUpdate(c.east(2),facing(Blocks.PISTON,Direction.WEST));
        set(l,c.east(3),Blocks.REDSTONE_BLOCK);
        for(var p:List.of(d,e,f,g,k))l.setBlockAndUpdate(p,facing(place,Direction.EAST));
        Container good=supply(l,d,Items.COBBLESTONE);
        Container bad=supply(l,e,Items.STICK);
        bad.setItem(3,new ItemStack(Items.STONE,4));
        Container blocked=supply(l,f,Items.DIRT);
        set(l,f.east(),Blocks.BEDROCK);
        var unsupported=a.above(94);
        l.setBlockAndUpdate(unsupported,facing(place,Direction.EAST));
        Container plant=supply(l,unsupported,Items.CACTUS);
        var loose=a.above(99);
        l.setBlockAndUpdate(loose,facing(place,Direction.EAST));
        set(l,loose.east(),Blocks.BARRIER);
        set(l,loose.west().below(),Blocks.STONE);
        var rear=Vec3.atCenterOf(loose.west());
        var looseItem=new ItemEntity(l,rear.x,rear.y,rear.z,new ItemStack(Items.OBSIDIAN,1),0,0,0);
        l.addFreshEntity(looseItem);
        set(l,g.west().below(),Blocks.STONE);
        var center=Vec3.atCenterOf(g.west());
        var ent=new ItemEntity(l,center.x,center.y,center.z,new ItemStack(Items.GLASS,2),0,0,0);
        l.addFreshEntity(ent);
        supply(l,k,Items.GOLD_BLOCK);
        set(l,k.east(),Blocks.BEDROCK);
        l.setBlockAndUpdate(k.east(2),facing(pick,Direction.WEST));
        h.runAfterDelay(5,()->{
            directions.forEach((p,dir)->{
                var side=dir.getAxis()==Direction.Axis.Y?Direction.WEST:Direction.UP;
                set(l,p.relative(side),Blocks.REDSTONE_BLOCK);
                set(l,p.east(3).relative(side),Blocks.REDSTONE_BLOCK);
            });
            h.assertTrue(l.getBlockState(c.east()).getBlock()==Blocks.PISTON_HEAD,"extended piston setup "+l.getBlockState(c.east()));
            for(var p:List.of(a,b,c,d,e,f,g,k,k.east(2),loose,unsupported))power(l,p);
            h.assertTrue(l.getBlockState(a.east()).getBlock()==Blocks.BEDROCK,"one tick delay");
            set(l,b.north(),Blocks.AIR);
            h.runAfterDelay(1,()->{
                directions.forEach((p,dir)->{
                    h.assertTrue(l.getBlockState(p.relative(dir)).isAir(),"break "+dir+" "+l.getBlockState(p)+" loaded "+l.shouldTickBlocksAt(p));
                    var result=l.getBlockState(p.east(3).relative(dir));
                    h.assertTrue(result.getBlock()==Blocks.OBSERVER && result.getValue(DirectionalBlock.FACING)==dir.getOpposite(),"place "+dir+" "+result);
                });
                System.out.println("PASS creative tab, drops, six axes for both machines and observer orientation");
                for(var p:List.of(a,b,c)) h.assertTrue(l.getBlockState(p.east()).isAir(),"break "+p+" actual "+l.getBlockState(p.east()));
                System.out.println("PASS bedrock, obsidian, extended piston head, short pulse");
                h.assertTrue(l.getBlockState(d.east()).getBlock()==Blocks.COBBLESTONE && good.getItem(2).getCount()==2,"barrel");
                h.assertTrue(l.getBlockState(g.east()).getBlock()==Blocks.GLASS && ent.getItem().getCount()==1,"ground stack");
                h.assertTrue(l.getBlockState(k.east()).getBlock()==Blocks.GOLD_BLOCK,"tick priorities");
                h.assertTrue(l.getBlockState(f.east()).getBlock()==Blocks.BEDROCK,"obstruction");
                for(var p:List.of(e,f,loose,unsupported)){
                    h.assertTrue(l.getEntitiesOfClass(ItemEntity.class,new AABB(p.east()).inflate(.5)).isEmpty(),"unexpected ejection "+p);
                }
                h.assertTrue(bad.getItem(2).getCount()==3 && bad.getItem(3).getCount()==4 && l.getBlockState(e.east()).isAir(),"non-block selection");
                h.assertTrue(blocked.getItem(2).getCount()==3,"blocked barrel");
                h.assertTrue(plant.getItem(2).getCount()==3 && l.getBlockState(unsupported.east()).isAir(),"unsupported cactus");
                h.assertTrue(looseItem.isAlive() && looseItem.getItem().getCount()==1 && looseItem.blockPosition().equals(loose.west()),"blocked ground stack");
                System.out.println("PASS no ejection or consumption for obstruction, unsupported plant, non-block and loose item");
                set(l,loose.east(),Blocks.AIR);
                set(l,f.east(),Blocks.AIR);
                set(l,a.east(),Blocks.BEDROCK);
                set(l,d.east(),Blocks.AIR);
                h.runAfterDelay(3,()->{
                    h.assertTrue(!l.getBlockState(a.east()).isAir() && l.getBlockState(d.east()).isAir(),"held power");
                    h.assertTrue(l.getBlockState(loose.east()).isAir() && l.getBlockState(f.east()).isAir(),"unexpected automatic retry");
                    for(var p:List.of(a,d,f,loose,e)){set(l,p.north(),Blocks.AIR);power(l,p);}
                    h.runAfterDelay(2,()->{
                        h.assertTrue(l.getBlockState(a.east()).isAir() && !l.getBlockState(d.east()).isAir(),"repeat pulse");
                        h.assertTrue(l.getBlockState(f.east()).getBlock()==Blocks.DIRT && blocked.getItem(2).getCount()==2,"barrel retry");
                        h.assertTrue(l.getBlockState(loose.east()).getBlock()==Blocks.OBSIDIAN && !looseItem.isAlive(),"ground retry");
                        h.assertTrue(bad.getItem(2).getCount()==3 && bad.getItem(3).getCount()==4,"non-block repeat");
                        System.out.println("PASS held power, fresh pulse after obstruction, exactly one consumed on success");
                        h.succeed();
                    });
                });
            });
        });
    }
}
