package com.sumax.launcher;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
public final class AvatarMotionCheck {
    private static void check(boolean pass, String message) { if (!pass) throw new AssertionError(message); }

    private static void checkRig(int mode, BufferedImage image) {
        AvatarRig.Model model=AvatarRig.model(mode);
        check(image.getWidth()==model.width && image.getHeight()==455, "rig calibration dimensions");
        AvatarRig.Mesh mesh=new AvatarRig.Mesh(mode);
        AvatarRig.Pose idle=new AvatarRig.Pose(), action=new AvatarRig.Pose(), face=new AvatarRig.Pose();
        AvatarRig.pose(idle,mode,0,800,800,AvatarRig.NONE,0,false,AvatarRig.CLOSED,0,0,false);
        AvatarRig.pose(action,mode,0,800,800,AvatarRig.GREET,600,false,AvatarRig.CLOSED,0,0,false);
        float[] a=new float[2],b=new float[2];
        mesh.landmark(model.rhx,model.rhy,idle,0,0,1,1,a);
        mesh.landmark(model.rhx,model.rhy,action,0,0,1,1,b);
        check(Math.hypot(a[0]-b[0],a[1]-b[1])>1.0,"greeting moves arm joint "+mode);
        mesh.landmark(model.nx,model.ny-30,idle,0,0,1,1,a);
        mesh.landmark(model.nx,model.ny-30,action,0,0,1,1,b);
        check(Math.hypot(a[0]-b[0],a[1]-b[1])>.25,"greeting moves head "+mode);
        AvatarRig.pose(face,mode,1,800,800,AvatarRig.NONE,0,true,AvatarRig.ROUND,.8f,0,false);
        check(face.mouth>.5f && face.round==1 && face.smile>0, "speech and smile "+mode);
        AvatarRig.pose(face,mode,4,800,800,AvatarRig.NONE,0,false,AvatarRig.CLOSED,0,0,false);
        check(face.mouth==0 && face.smile<0 && face.head>5, "sad expression "+mode);
        boolean blink=false, open=false;
        for(long t=0;t<5200;t+=10){float v=AvatarRig.blink(t,mode);blink|=v>.95f;open|=v==0;}
        check(blink&&open,"blink cycles "+mode);
        AvatarRig.Pose smooth=new AvatarRig.Pose();
        AvatarRig.pose(action,mode,6,800,800,AvatarRig.LAUGH,800,false,AvatarRig.CLOSED,0,0,false);
        check(action.mouth>.1f&&action.smile>.5f,"laugh facial acting");
        smooth.approach(action,.016f);check(smooth.mouth>0&&smooth.mouth<action.mouth,"smooth mouth transition");
        for(int i=0;i<100;i++)smooth.approach(action,.016f);
        check(Math.abs(smooth.mouth-action.mouth)<.001f,"pose converges");
        AvatarRig.pose(action,mode,3,800,800,AvatarRig.NONE,0,false,AvatarRig.CLOSED,0,0,false);
        check(action.eyeOpen>.2f,"surprise eye opening");
        AvatarRig.pose(action,mode,5,800,800,AvatarRig.NONE,0,false,AvatarRig.CLOSED,0,0,false);
        check(action.eyeOpen<0,"anger eye narrowing");
        AvatarRig.pose(action,mode,0,800,800,AvatarRig.BOW,800,false,AvatarRig.CLOSED,0,0,false);
        check(action.head>idle.head+4,"bow head movement");
        AvatarRig.pose(action,mode,0,800,800,AvatarRig.SHRUG,650,false,AvatarRig.CLOSED,0,0,false);
        check(Math.abs(action.elbowL-idle.elbowL)>3,"shrug arm movement");
        AvatarRig.pose(action,mode,0,800,800,AvatarRig.WAVE_LEFT,650,false,AvatarRig.CLOSED,0,0,false);
        check(Math.abs(action.elbowL-idle.elbowL)>5 && Math.abs(action.elbowR-idle.elbowR)<.001f,"screen-left independent arm");
        AvatarRig.pose(action,mode,0,800,800,AvatarRig.WAVE_RIGHT,650,false,AvatarRig.CLOSED,0,0,false);
        check(Math.abs(action.elbowR-idle.elbowR)>5 && Math.abs(action.elbowL-idle.elbowL)<.001f,"screen-right independent arm");
        for(int emotion=0;emotion<7;emotion++) for(int gesture=0;gesture<=AvatarRig.POINT_RIGHT;gesture++) {
            AvatarRig.pose(action,mode,emotion,1700,600,gesture,650,true,AvatarRig.OPEN,.8f,.7f,false);
            float[] vertices=mesh.deform(action,0,0,1,1);
            check(vertices.length==AvatarRig.POINTS*2,"mesh dimensions");
            for(int i=0;i<vertices.length;i+=2){
                check(Float.isFinite(vertices[i]) && Float.isFinite(vertices[i+1]),"finite vertex");
                check(Math.abs(vertices[i]-mesh.rest[i])<65 && Math.abs(vertices[i+1]-mesh.rest[i+1])<65,"bounded joint deformation");
            }
        }
    }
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
            checkRig(m,image);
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
        check(AvatarRig.viseme("moon")==AvatarRig.ROUND && AvatarRig.viseme("cat")==AvatarRig.OPEN && AvatarRig.viseme("see")==AvatarRig.OPEN && AvatarRig.viseme("hi")==AvatarRig.WIDE && AvatarRig.viseme("")==AvatarRig.CLOSED,"viseme classification");
        check(AvatarActing.action("bow")==AvatarRig.BOW && AvatarActing.action("laugh")==AvatarRig.LAUGH && AvatarActing.action("shrug")==AvatarRig.SHRUG,"extended actions");
        check(AvatarActing.action("wave")==AvatarRig.GREET && AvatarActing.action("nod")==AvatarRig.NOD && AvatarActing.action("cheer")==AvatarRig.CHEER && AvatarActing.action("time")==AvatarRig.NONE,"local actions");
        check(AvatarActing.speechShape("map",0)==AvatarRig.CLOSED && AvatarActing.speechShape("map",.5f)==AvatarRig.OPEN && AvatarActing.speechShape("map",.99f)==AvatarRig.CLOSED,"per-letter speech shapes");
        check(AvatarActing.openness(AvatarRig.CLOSED,.5f,3)==0,"closed consonant mouth");
        for(int m=0;m<3;m++){int delay=new int[]{150,160,180}[m];check(AvatarActing.frame(m,0)==0 && AvatarActing.frame(m,delay*8)==8 && AvatarActing.frame(m,delay*9)==0,"cinematic frame timing");}
        AvatarActing.SpeechTiming speech=new AvatarActing.SpeechTiming();
        speech.begin("map, moon!",1000,1);
        check(speech.shape(1000)==AvatarRig.CLOSED,"fallback closed consonant");
        check(speech.shape(1080)==AvatarRig.OPEN,"fallback vowel");
        check(speech.shape(1250)==AvatarRig.CLOSED,"fallback comma pause");
        check(speech.shape(10000)==AvatarRig.CLOSED,"fallback ends, no looping");
        speech.range(5,9,2000);
        check(speech.shape(2000)==AvatarRig.CLOSED && speech.shape(2070)==AvatarRig.ROUND,"playback range resync");
        check(speech.shape(2500)==AvatarRig.CLOSED,"range ends in silence");
        speech.clear();
        check(speech.shape(2070)==AvatarRig.CLOSED,"cancellation clears speech");
        check(AvatarActing.action("wave left")==AvatarRig.WAVE_LEFT && AvatarActing.action("point right")==AvatarRig.POINT_RIGHT,"independent commands");
        System.out.println("PASS: playback-anchored speech timing, fallback pauses, cancellation and independent left/right gestures.");
        System.out.println("PASS: extended gestures, smooth emotion blending, facial acting, per-letter speech shapes and cinematic frame timing.");
        System.out.println("PASS: three original sprites, seven emotional poses, calibrated joint meshes, independent head and arm gestures, blink cycles, coarse visemes, bounded vertices.");
    }
}
