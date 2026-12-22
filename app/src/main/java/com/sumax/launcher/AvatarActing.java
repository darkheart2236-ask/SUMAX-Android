package com.sumax.launcher;

/** Local command and timing logic, independent of the Android renderer. */
final class AvatarActing {
    static int action(String command) {
        switch(command){
            case "wave": case "greet": case "wave to me": return AvatarRig.GREET;
            case "nod": case "nod your head": return AvatarRig.NOD;
            case "cheer": case "celebrate": return AvatarRig.CHEER;
            case "bow": return AvatarRig.BOW;
            case "laugh": return AvatarRig.LAUGH;
            case "shrug": return AvatarRig.SHRUG;
            default: return AvatarRig.NONE;
        }
    }
    static String actionLabel(int action){
        switch(action){case AvatarRig.GREET:return "Greeting";case AvatarRig.NOD:return "Acknowledging";case AvatarRig.CHEER:return "Celebrating";case AvatarRig.BOW:return "Bowing";case AvatarRig.LAUGH:return "Laughing";case AvatarRig.SHRUG:return "Shrugging";case AvatarRig.LISTEN:return "Listening";default:return "";}
    }
    static int actionEmotion(int action){
        switch(action){case AvatarRig.CHEER:case AvatarRig.LAUGH:return 6;case AvatarRig.SHRUG:return 2;case AvatarRig.BOW:return 0;default:return 1;}
    }
    static int reaction(int emotion) {
        switch(emotion){
            case 1:return AvatarRig.GREET;
            case 2:return AvatarRig.LISTEN;
            case 3:case 4:case 5:return AvatarRig.NOD;
            case 6:return AvatarRig.CHEER;
            default:return AvatarRig.NONE;
        }
    }
    static int speechShape(String word,float fraction) {
        if(word==null||word.isEmpty())return AvatarRig.CLOSED;
        int n=word.length();
        int i=Math.min(n-1,Math.max(0,(int)(AvatarRig.clamp(fraction,0,.9999f)*n)));
        char c=Character.toLowerCase(word.charAt(i));
        if("bmpபமबमप".indexOf(c)>=0||!Character.isLetterOrDigit(c))return AvatarRig.CLOSED;
        if("ouōūொோௌுூोौुू".indexOf(c)>=0)return AvatarRig.ROUND;
        if("iyēīஇஈிீइईिी".indexOf(c)>=0)return AvatarRig.WIDE;
        if("aeāஅஆஎஏऐएाअआ".indexOf(c)>=0)return AvatarRig.OPEN;
        return AvatarRig.viseme(word);
    }
    static float openness(int shape,float fraction,int length){
        if(shape==AvatarRig.CLOSED)return 0;
        float cell=AvatarRig.clamp(fraction,0,.9999f)*Math.max(1,length);
        float phase=cell-(int)cell;
        // Keep vowel shapes visible while allowing a smooth release at each boundary.
        return .35f+.65f*(float)Math.sin(Math.PI*phase);
    }
    static int frame(int mode,long elapsed) {
        int delay=new int[]{150,160,180}[AvatarMotion.clampMode(mode)];
        return (int)(Math.max(0,elapsed)/delay%9);
    }
}
