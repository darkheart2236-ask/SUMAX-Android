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
            case "wave left": return AvatarRig.WAVE_LEFT;
            case "wave right": return AvatarRig.WAVE_RIGHT;
            case "point left": return AvatarRig.POINT_LEFT;
            case "point right": return AvatarRig.POINT_RIGHT;
            default: return AvatarRig.NONE;
        }
    }
    static String actionLabel(int action){
        switch(action){case AvatarRig.GREET:return "Greeting";case AvatarRig.NOD:return "Acknowledging";case AvatarRig.CHEER:return "Celebrating";case AvatarRig.BOW:return "Bowing";case AvatarRig.LAUGH:return "Laughing";case AvatarRig.SHRUG:return "Shrugging";case AvatarRig.WAVE_LEFT:return "Waving left";case AvatarRig.WAVE_RIGHT:return "Waving right";case AvatarRig.POINT_LEFT:return "Pointing left";case AvatarRig.POINT_RIGHT:return "Pointing right";case AvatarRig.LISTEN:return "Listening";default:return "";}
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
        if("bmpபமबमप".indexOf(c)>=0)return AvatarRig.CLOSED;
        if("ouōūொோௌுூोौुू".indexOf(c)>=0)return AvatarRig.ROUND;
        if("iyēīஇஈிீइईिी".indexOf(c)>=0)return AvatarRig.WIDE;
        if("aeāஅஆஎஏऐएाअआ".indexOf(c)>=0)return AvatarRig.OPEN;
        return Character.isLetterOrDigit(c)?AvatarRig.viseme(word):AvatarRig.CLOSED;
    }
    static float openness(int shape,float fraction,int length){
        if(shape==AvatarRig.CLOSED)return 0;
        float cell=AvatarRig.clamp(fraction,0,.9999f)*Math.max(1,length);
        float phase=cell-(int)cell;
        // Keep vowel shapes visible while allowing a smooth release at each boundary.
        return .35f+.65f*(float)Math.sin(Math.PI*phase);
    }
    /**
     * Playback-clock driven, approximate grapheme visemes. Range callbacks override
     * the whole-utterance estimate. Never recycle finished speech into a fake loop.
     * All calls are on the rendering/UI thread.
     */
    static final class SpeechTiming {
        private String text="";
        private float rate=1;
        private long anchor;
        private int[] ends=new int[0], shapes=new int[0];
        void begin(String value,long now,float speed) {
            text=value==null?"":value;
            rate=AvatarRig.clamp(speed,.4f,2f);
            bind(0,text.length(),now);
        }
        void range(int start,int end,long now) {
            int a=Math.max(0,Math.min(start,text.length())),b=Math.max(a,Math.min(end,text.length()));
            if(a<b)bind(a,b,now);
        }
        void clear(){text="";ends=new int[0];shapes=new int[0];anchor=0;}
        private void bind(int a,int b,long now) {
            anchor=now;ends=new int[b-a];shapes=new int[b-a];
            int elapsed=0;
            for(int i=a;i<b;i++){
                char c=Character.toLowerCase(text.charAt(i));
                int ms=65, shape;
                if(Character.isWhitespace(c)){ms=70;shape=AvatarRig.CLOSED;}
                else if(",;:".indexOf(c)>=0){ms=180;shape=AvatarRig.CLOSED;}
                else if(".!?".indexOf(c)>=0){ms=250;shape=AvatarRig.CLOSED;}
                else if(Character.getType(c)==Character.NON_SPACING_MARK || Character.getType(c)==Character.COMBINING_SPACING_MARK){
                    // Visible vowel signs get a short cell rather than a silent punctuation pause.
                    ms=45;shape=speechShape(text.substring(i,i+1),0);
                }else{shape=speechShape(text.substring(i,i+1),0);}
                elapsed+=Math.max(20,Math.round(ms/rate));ends[i-a]=elapsed;shapes[i-a]=shape;
            }
        }
        private int index(long now){
            long t=now-anchor;
            if(t<0||ends.length==0||t>=ends[ends.length-1])return -1;
            int i=java.util.Arrays.binarySearch(ends,(int)t+1);
            return i>=0?i:-i-1;
        }
        int shape(long now){int i=index(now);return i<0?AvatarRig.CLOSED:shapes[i];}
        float openness(long now){
            int i=index(now);if(i<0||shapes[i]==AvatarRig.CLOSED)return 0;
            int start=i==0?0:ends[i-1];
            float phase=(now-anchor-start)/(float)(ends[i]-start);
            return .35f+.65f*(float)Math.sin(Math.PI*phase);
        }
    }
    static int frame(int mode,long elapsed) {
        int delay=new int[]{150,160,180}[AvatarMotion.clampMode(mode)];
        return (int)(Math.max(0,elapsed)/delay%9);
    }
}
