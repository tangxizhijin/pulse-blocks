import com.mojang.serialization.JsonOps;
import com.google.gson.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.world.level.block.Blocks;
import java.io.*;
import javax.imageio.ImageIO;
import java.nio.charset.StandardCharsets;

public class CheckAssets {
    static Reader read(String name) {
        var stream = CheckAssets.class.getResourceAsStream("/assets/pulseblocks/"+name+".json");
        return new InputStreamReader(stream,StandardCharsets.UTF_8);
    }
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        net.minecraft.client.ClientBootstrap.bootstrap();
        for(String n:new String[]{"pickaxe_block","place_block"}) {
            ClientItem.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseReader(read("items/"+n))).getOrThrow();
            var models=BlockStateModelDispatcher.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseReader(read("blockstates/"+n))).getOrThrow();
            if(models.instantiate(Blocks.DISPENSER.getStateDefinition(),()->n).size()!=12)throw new AssertionError();
            for(String suffix:new String[]{"","_on"}) {
                var path="models/block/"+n+suffix;
                var m=CuboidModel.fromStream(read(path));
                if(m.parent()==null || CheckAssets.class.getResource("/assets/"+m.parent().getNamespace()+"/models/"+m.parent().getPath()+".json")==null)throw new AssertionError();
                for(var s:JsonParser.parseReader(read(path)).getAsJsonObject().getAsJsonObject("textures").entrySet()){
                    String[] t=s.getValue().getAsString().split(":");
                    var img=ImageIO.read(CheckAssets.class.getResourceAsStream("/assets/"+t[0]+"/textures/"+t[1]+".png"));
                    int size=t[1].equals("block/place_block_front")?32:16;
                    if(img.getWidth()!=size || img.getHeight()!=size)throw new AssertionError(t[1]);
                }
            }
            System.out.println("PASS item, 12 variants, models and textures: "+n);
        }
    }
}
