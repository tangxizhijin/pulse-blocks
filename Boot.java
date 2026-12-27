import net.fabricmc.loader.impl.launch.knot.Knot;
import net.fabricmc.api.EnvType;
public class Boot {
 public static void main(String[] args)throws Exception{
   var loader=new Knot(EnvType.SERVER).init(new String[0]);
   loader.loadClass("net.minecraft.server.Main").getMethod("main",String[].class).invoke(null,(Object)new String[]{"--initSettings"});
   loader.loadClass("net.minecraft.gametest.Main").getMethod("main",String[].class).invoke(null,(Object)args);
 }
}
