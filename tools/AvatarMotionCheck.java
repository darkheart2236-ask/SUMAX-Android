package com.sumax.launcher;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
public final class AvatarMotionCheck {
    private static void check(boolean pass, String message) { if (!pass) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        check(AvatarMotion.clampMode(-9) == 0 && AvatarMotion.clampMode(99) == 2, "mode bounds");
        check(AvatarMotion.clampEmotion(-9) == 0 && AvatarMotion.clampEmotion(99) == 6, "emotion bounds");
        for (int m = 0; m < 3; m++) {
            File file = new File("app/src/main/assets", AvatarMotion.calmAsset(m));
            BufferedImage image = ImageIO.read(file);
            check(image != null && image.getColorModel().hasAlpha(), "transparent PNG " + m);
            boolean clear = false, visible = false;
            for (int y=0; y<image.getHeight(); y++) for(int x=0; x<image.getWidth(); x++) {
                int alpha = image.getRGB(x,y) >>> 24;
                clear |= alpha == 0; visible |= alpha > 128;
            }
            check(clear && visible, "nonblank cutout " + m);
            java.util.Set<String> postures = new java.util.HashSet<>();
            for(int e=0; e<7; e++) {
                AvatarMotion.Frame a = AvatarMotion.frame(m,e,0,0,false);
                AvatarMotion.Frame b = AvatarMotion.frame(m,e,450,0,false);
                AvatarMotion.Frame s = AvatarMotion.frame(m,e,450,1,false);
                postures.add(a.y + ":" + a.angle + ":" + a.scale);
                check(a.y != b.y || a.angle != b.angle, "animated emotion " + e);
                check(s.energy > b.energy, "speech energy " + e);
                check(AvatarMotion.asset(m,e,true).endsWith("_speaking.png"), "speech frame path");
                for(int t=0;t<3000;t+=17) {
                    AvatarMotion.Frame f=AvatarMotion.frame(m,e,t,1,false);
                    check(Float.isFinite(f.scale) && f.scale>.85f && f.scale<1.15f && Math.abs(f.angle)<10 && Math.abs(f.y)<.1, "safe motion range");
                }
            }
            check(postures.size()==7, "all emotions have distinct postures " + m);
        }
        System.out.println("PASS: three transparent original sprites, seven distinct animated reactions per mode, speech response, bounded motion.");
    }
}
