import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.Random;

// Original 16px sprites with a 32px hand. The observer model supplies both sides.
class Artwork {
    static final File DIR = new File("resources/assets/pulseblocks/textures/block");
    static final Random RNG = new Random(2313);
    static BufferedImage tile;
    static void plate(boolean rails) {
        tile = new BufferedImage(16,16,BufferedImage.TYPE_INT_RGB);
        for (int y=0; y<16; y++) for(int x=0; x<16; x++) {
            int v;
            if (x==0 || x==15 || y==0 || y==15) v=48;
            else if (rails && (y==1 || y==13)) v=148;
            else if (rails && (y==2 || y==14)) v=88;
            else if (rails && (y==3 || y==12)) v=44;
            else if (x==1 || y==1) v=152;
            else if (x==14 || y==14) v=76;
            else v=rails ? 66 : 108;
            v+=RNG.nextInt(25)-12;
            tile.setRGB(x,y,(v<<16)|(v<<8)|v+2);
        }
    }
    static void stamp(int x,int y,String... rows) {
        String keys="0123456789ABCDEFabcdefghijklm";
        int[] palette={
           0x1b1b20,0x303137,0x484950,0x686971,0x97999b,0xbabdbb,0xe2e3da,0x101116,
           0x582123,0xf33b24,0x0f5354,0x13a39e,0x42e4d6,0x9afff1,0xb97b38,0xfac668,
           0x60391e,0x986034,0xd58d47,0xffdd91,0xe1ab56,0xff9e58,0xa32518,
           0xffefab,0xf6ce68,0xdca541,0xad702b,0x764320,0x41261b};
        for(String row:rows) {
            if (row.length()+x>tile.getWidth()) throw new IllegalArgumentException(row);
            for(int i=0;i<row.length();i++) {
                int k=keys.indexOf(row.charAt(i));
                if(k>=0)tile.setRGB(x+i,y,palette[k]);
            }
            y++;
        }
    }
    static void save(String name) throws Exception {
        ImageIO.write(tile,"PNG",new File(DIR,name+".png"));
    }
    public static void main(String[] args) throws Exception {
        DIR.mkdirs();
        plate(true);
        stamp(1,3,
         "...000000..00.",
         "....0DDCC00c0.",
         ".....00BCDC0..",
         ".......0BCDC0.",
         "......0Eb0CC0.",
         ".....0Eb0.0BC0",
         "....0Eb0...0C0",
         "...0Eb0....0B0",
         "..0Eb0......00",
         ".0Eb0.........",
         ".000..........");
        save("pickaxe_block_front");
        plate(true);
        // Brass actuator, recessed front plate
        var face=new BufferedImage(32,32,BufferedImage.TYPE_INT_RGB);
        for(int x=0;x<32;x++) for(int y=0;y<32;y++){
            int color=tile.getRGB(x/2,y/2);
            if(x>=4&&x<28&&y>=5&&y<27) color=x==4||x==27||y==5||y==26?0x303035:0x202026;
            face.setRGB(x,y,color);
        }
        tile=face;
        stamp(4,3,
         ".................0000",
         "................0hhii0",
         "...............0hiijjk0",
         "..............0hiijjkl0",
         ".............0hiijkkl0",
         "............0lhiikll0",
         ".....000...0hlljkml0",
         "....0hii0.0hijkllm0",
         "...0ijjkliiijjklmhijk0",
         "...0jjklhiijjjlmhijjkl0",
         "...0jklhiiijjlmhijjklm0",
         "...0klhiiijjjkmijjklmhi0",
         "...0lhiiijjjjjlmkkllhijk0",
         "..000iiijjkkjjklmllijjkl0",
         ".06540ijjk54kjjklljjjkl0",
         "0543330jjk23kjjklmjkkl0",
         "04332230jjkkjjklllmll0",
         ".02322230jjjjkllklmm0",
         "..02222330jjklmkl00",
         "...02222330llmkl0",
         "....022223300ll0",
         ".....0222232000",
         "......022220",
         ".......0000");
        save("place_block_front");
        plate(false);
        stamp(2,2,
         "...155551...",
         "...145541...",
         "...145541...",
         "...144441...",
         "...144441...",
         "155544445551",
         ".1544444451.",
         "..15444451..",
         "...154451...",
         "....1551....",
         ".....11.....");
        save("arrow");
        plate(true);
        stamp(3,4,".11111111.","1455555541","1377777731","1377777731",
                  "1377777731","1377777731","1233333321",".11111111.");
        stamp(6,12,"1001","1881","1001");
        save("intake");
        stamp(6,12,"1gg1","g99g","1gg1");
        save("intake_on");
    }
}
