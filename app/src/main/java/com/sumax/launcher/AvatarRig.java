package com.sumax.launcher;

/**
 * CPU skinning of the original transparent sprite. Source-space landmarks are
 * calibrated against each supplied 455-pixel-high character. Smooth joint
 * weights keep the original texture continuous at the bones.
 */
final class AvatarRig {
    static final int COLS = 56, ROWS = 120;
    static final int POINTS = (COLS + 1) * (ROWS + 1);
    static final int NONE = 0, GREET = 1, NOD = 2, CHEER = 3, LISTEN = 4, BOW = 5, LAUGH = 6, SHRUG = 7, WAVE_LEFT = 8, WAVE_RIGHT = 9, POINT_LEFT = 10, POINT_RIGHT = 11;
    static final int CLOSED = 0, OPEN = 1, WIDE = 2, ROUND = 3;
    private static final float PI = (float)Math.PI;
    private static final float[] HEAD = {0,-5,7,-7,12,-6,-9};
    private static final float[] CHEST = {0,-1,2,-3,5,-3,-4};
    private static final float[] ARM = {0,-6,-3,-10,3,-8,-12};

    /** Neck, pelvis, two shoulders/elbows/hands, knees, eyes, mouth. */
    static final class Model {
        final int width; final float nx,ny,px,py;
        final float lx,ly,lex,ley,lhx,lhy,rx,ry,rex,rey,rhx,rhy;
        final float lkx,lky,rkx,rky,e1x,e1y,e2x,e2y,mx,my;
        final boolean helmet;
        Model(int width, boolean helmet, float... a) {
            this.width=width; this.helmet=helmet;
            nx=a[0];ny=a[1];px=a[2];py=a[3];
            lx=a[4];ly=a[5];lex=a[6];ley=a[7];lhx=a[8];lhy=a[9];
            rx=a[10];ry=a[11];rex=a[12];rey=a[13];rhx=a[14];rhy=a[15];
            lkx=a[16];lky=a[17];rkx=a[18];rky=a[19];
            e1x=a[20];e1y=a[21];e2x=a[22];e2y=a[23];mx=a[24];my=a[25];
        }
    }
    static final Model[] MODELS = {
        new Model(207,false, 110,64,105,187, 79,91,57,145,49,194, 151,88,158,139,135,180, 87,302,138,311, 98,39,111,35,104,49),
        new Model(186,true, 83,83,91,201, 49,105,43,157,37,204, 123,104,140,165,158,223, 72,305,131,313, 74,63,88,63,83,73),
        new Model(159,false, 72,60,67,171, 35,93,29,145,17,200, 109,95,121,147,131,208, 68,294,93,294, 55,40,68,36,62,50)
    };
    static Model model(int mode) { return MODELS[AvatarMotion.clampMode(mode)]; }
    static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
    static float smooth(float v){v=clamp(v,0,1);return v*v*(3-2*v);}
    static float sin(float v){return (float)Math.sin(v);}
    static float cos(float v){return (float)Math.cos(v);}
    static float rad(float deg){return deg*PI/180f;}
    static float blink(long time, int mode) {
        // Natural short close/hold/open; stagger between personalities.
        long t=Math.floorMod(time+1200L+mode*913L, 4200L+mode*330L);
        if(t<90)return smooth(t/90f);
        if(t<130)return 1;
        if(t<240)return 1-smooth((t-130)/110f);
        return 0;
    }
    static int viseme(CharSequence word) {
        // Coarse visemes from the TTS playback word timing, not phoneme alignment.
        if(word==null || word.length()==0)return CLOSED;
        for(int i=0;i<word.length();i++) {
            char c=Character.toLowerCase(word.charAt(i));
            if("ouōūொோௌுூोौुू".indexOf(c)>=0)return ROUND;
            if("aeāஅஆஎஏऐएाअआ".indexOf(c)>=0)return OPEN;
            if("iyīஇஈிீइईिी".indexOf(c)>=0)return WIDE;
        }
        return OPEN;
    }
    static long duration(int action) {
        switch(action){case GREET:return 1600;case NOD:return 1150;case CHEER:return 1450;case LISTEN:return 1300;case BOW:return 1850;case LAUGH:return 2100;case SHRUG:return 1600;case WAVE_LEFT:case WAVE_RIGHT:return 1750;case POINT_LEFT:case POINT_RIGHT:return 1450;default:return 0;}
    }
    static final class Pose {
        float chest,head,headX,shoulderL,shoulderR,elbowL,elbowR,kneeL,kneeR,breath,cape,blink,mouth,round,wide,smile,brow,eyeGlow,eyeOpen,look,cheek;
        float hc,hs,cc,cs,lc,ls,rc,rs,elc,els,erc,ers,klc,kls,krc,krs;
        // Frame-rate independent easing prevents hard snaps when speech, touch or emotion changes.
        void approach(Pose target,float dt) {
            float body=1-(float)Math.exp(-dt*13), face=1-(float)Math.exp(-dt*25);
            chest+=body*(target.chest-chest);head+=body*(target.head-head);headX+=body*(target.headX-headX);
            shoulderL+=body*(target.shoulderL-shoulderL);shoulderR+=body*(target.shoulderR-shoulderR);
            elbowL+=body*(target.elbowL-elbowL);elbowR+=body*(target.elbowR-elbowR);
            kneeL+=body*(target.kneeL-kneeL);kneeR+=body*(target.kneeR-kneeR);
            breath+=body*(target.breath-breath);cape+=body*(target.cape-cape);
            blink=target.blink;mouth+=face*(target.mouth-mouth);round+=face*(target.round-round);
            wide+=face*(target.wide-wide);smile+=face*(target.smile-smile);brow+=face*(target.brow-brow);
            eyeGlow+=face*(target.eyeGlow-eyeGlow);eyeOpen+=face*(target.eyeOpen-eyeOpen);
            look+=face*(target.look-look);cheek+=face*(target.cheek-cheek);
            matrices();
        }
        void matrices(){
            hc=cos(rad(head));hs=sin(rad(head));cc=cos(rad(chest));cs=sin(rad(chest));
            lc=cos(rad(shoulderL));ls=sin(rad(shoulderL));rc=cos(rad(shoulderR));rs=sin(rad(shoulderR));
            elc=cos(rad(elbowL));els=sin(rad(elbowL));erc=cos(rad(elbowR));ers=sin(rad(elbowR));
            klc=cos(rad(kneeL));kls=sin(rad(kneeL));krc=cos(rad(kneeR));krs=sin(rad(kneeR));
        }
    }
    static void pose(Pose p,int mode,int emotion,long clock,long elapsed,int action,long actionAge,
                     boolean speaking,int viseme,float mouthEnvelope,float gazeX,boolean reduced){
        int e=AvatarMotion.clampEmotion(emotion);
        float strength=reduced?.35f:1f;
        float t=clock/(mode==1?790f:mode==2?560f:650f);
        float idle=sin(t), swing=sin(t*.63f), activation=smooth(elapsed/220f);
        float envelope=actionAge<0||actionAge>=duration(action)?0:
                Math.min(smooth(actionAge/180f),smooth((duration(action)-actionAge)/260f));
        float gesture=sin(actionAge/115f)*envelope;
        float nod=sin(actionAge/170f)*envelope;
        p.chest=(CHEST[e]*activation+idle*1.15f)*strength;
        p.head=(HEAD[e]*activation+swing*2.6f+gazeX*5)*strength;
        p.headX=gazeX*3.5f*strength;
        p.shoulderL=(ARM[e]+idle*1.8f)*strength;
        p.shoulderR=(-ARM[e]*.75f+swing*2)*strength;
        p.elbowL=(idle*2.5f+mouthEnvelope*3.5f)*strength;
        p.elbowR=(-swing*2.1f-mouthEnvelope*4.5f)*strength;
        p.kneeL=idle*1.15f*strength;p.kneeR=-swing*1.4f*strength;
        if(action==GREET){p.head-=4*envelope*strength;p.shoulderR-=12*envelope*strength;p.elbowR+=(15+7*gesture)*envelope*strength;}
        if(action==NOD){p.head+=(9*nod)*strength;p.chest+=4*nod*strength;}
        if(action==CHEER){p.shoulderL-=10*envelope*strength;p.shoulderR+=10*envelope*strength;p.elbowL+=8*gesture*strength;p.elbowR-=8*gesture*strength;}
        if(action==LISTEN){p.head+=4*envelope*strength;p.headX+=2*envelope*strength;}
        if(action==BOW){float bow=sin(PI*clamp(actionAge/(float)duration(BOW),0,1))*envelope;
            p.head+=11*bow*strength;p.chest+=5*bow*strength;p.kneeL+=3*bow*strength;p.kneeR-=3*bow*strength;}
        if(action==LAUGH){float laugh=sin(actionAge/85f)*envelope;
            p.chest+=2.5f*laugh*strength;p.head-=5*envelope*strength;p.shoulderL+=4*laugh*strength;p.shoulderR-=4*laugh*strength;}
        if(action==SHRUG){p.shoulderL-=7*envelope*strength;p.shoulderR+=7*envelope*strength;
            p.elbowL-=10*envelope*strength;p.elbowR+=10*envelope*strength;p.head-=4*envelope*strength;}
        if(action==WAVE_LEFT){p.shoulderL-=9*envelope*strength;p.elbowL-=(10+6*gesture)*envelope*strength;}
        if(action==WAVE_RIGHT){p.shoulderR+=9*envelope*strength;p.elbowR+=(10+6*gesture)*envelope*strength;}
        if(action==POINT_LEFT){p.shoulderL+=11*envelope*strength;p.elbowL-=9*envelope*strength;p.head-=3*envelope*strength;}
        if(action==POINT_RIGHT){p.shoulderR-=11*envelope*strength;p.elbowR+=9*envelope*strength;p.head+=3*envelope*strength;}
        // Speech beats animate different arms, with mode-specific pacing and no motion during a pause.
        if(speaking){
            float beat=mouthEnvelope*strength;
            float side=sin(clock/(mode==1?580f:mode==2?380f:465f));
            p.head+=sin(clock/205f)*2.2f*beat;
            p.elbowL-=Math.max(0,side)*5*beat;
            p.elbowR+=Math.max(0,-side)*5*beat;
        }
        p.breath=(idle*1.25f+.5f)*strength;p.cape=sin(t*.8f)*4*strength;
        p.blink=blink(clock,mode);
        p.smile=(e==1?.85f:e==6?1:e==4?-.75f:e==5?-.55f:0)*activation;
        p.brow=(e==2?.35f:e==3?.8f:e==4?.45f:e==5?-.9f:0)*activation;
        p.round=viseme==ROUND?1:0;p.wide=viseme==WIDE?1:0;
        p.eyeOpen=(e==3?.42f:e==5?-.27f:e==4?-.18f:e==1?-.1f:0)*activation;
        p.look=clamp(gazeX+sin(clock/2100f)*.16f,-1,1);
        p.cheek=(e==1||e==6?.6f:e==4?-.3f:0)*activation;
        if(action==LAUGH){p.smile=Math.max(p.smile,envelope);p.cheek=Math.max(p.cheek,envelope);p.eyeOpen-=.18f*envelope;}
        if(action==SHRUG)p.brow+=.35f*envelope;
        p.mouth=speaking?clamp(mouthEnvelope*(viseme==CLOSED?.25f:viseme==WIDE?.55f:1),0,1):
                (e==3?.38f*activation:0);
        if(action==LAUGH&&!speaking)p.mouth=Math.max(p.mouth,envelope*(.35f+.45f*Math.abs(sin(actionAge/85f))));
        p.eyeGlow=clamp((1-p.blink)*(.55f+p.mouth*.3f+Math.abs(p.brow)*.12f),0,1);
        // The source is flattened. Bound joint rotations to avoid stretching
        // the weapon/cape or exposing pixels that were occluded in the art.
        p.head=clamp(p.head,-13,13);p.chest=clamp(p.chest,-5.5f,5.5f);
        p.shoulderL=clamp(p.shoulderL,-13,13);p.shoulderR=clamp(p.shoulderR,-13,13);
        p.elbowL=clamp(p.elbowL,-16,16);p.elbowR=clamp(p.elbowR,-16,16);p.kneeL=clamp(p.kneeL,-5,5);p.kneeR=clamp(p.kneeR,-5,5);
        p.matrices();
    }
    private static float distanceToSegment(float x,float y,float ax,float ay,float bx,float by){
        float dx=bx-ax,dy=by-ay;
        float t=clamp(((x-ax)*dx+(y-ay)*dy)/(dx*dx+dy*dy),0,1);
        float ex=x-(ax+t*dx),ey=y-(ay+t*dy);
        return (float)Math.sqrt(ex*ex+ey*ey);
    }
    private static float falloff(float distance,float radius){return 1-smooth(distance/radius);}
    private static float patch(float x,float y,float cx,float cy,float rx,float ry){
        float a=(x-cx)/rx,b=(y-cy)/ry;return 1-smooth((float)Math.sqrt(a*a+b*b));
    }
    // A skin bind cache: no per-frame allocation or material modification.
    static final class Mesh {
        final Model m;
        final float[] rest=new float[POINTS*2], weights=new float[POINTS*8], vertices=new float[POINTS*2];
        final float[] tmp=new float[2], wtmp=new float[8];
        Mesh(int mode){
            m=model(mode);
            for(int row=0;row<=ROWS;row++)for(int col=0;col<=COLS;col++){
                int i=row*(COLS+1)+col;float x=col*m.width/(float)COLS,y=row*455f/ROWS;
                rest[i*2]=x;rest[i*2+1]=y;bind(x,y,weights,i*8);
            }
        }
        private void bind(float x,float y,float[] w,int k){
            w[k]=1-smooth((y-m.py+22)/65f); // chest/pelvis
            w[k+1]=1-smooth((y-m.ny+8)/29f); // head / neck
            float l=Math.min(distanceToSegment(x,y,m.lx,m.ly,m.lex,m.ley),
                    distanceToSegment(x,y,m.lex,m.ley,m.lhx,m.lhy));
            float r=Math.min(distanceToSegment(x,y,m.rx,m.ry,m.rex,m.rey),
                    distanceToSegment(x,y,m.rex,m.rey,m.rhx,m.rhy));
            float side=smooth((m.px-x+5)/33f), right=smooth((x-m.px+5)/33f);
            w[k+2]=falloff(l,40)*side*(1-w[k+1]);
            w[k+3]=w[k+2]*smooth((y-m.ley+14)/36f);
            w[k+4]=falloff(r,40)*right*(1-w[k+1]);
            w[k+5]=w[k+4]*smooth((y-m.rey+14)/36f);
            w[k+6]=smooth((y-m.lky+24)/55f)*side;
            w[k+7]=smooth((y-m.rky+24)/55f)*right;
        }
        private void map(float x,float y,float[] w,int k,Pose p,float[] out,int index){
            float dx=0,dy=0;
            // Each bone contributes its weighted displacement from rest pose.
            float a=x-m.px,b=y-m.py;
            dx+=(a*p.cc-b*p.cs-a)*w[k];dy+=(a*p.cs+b*p.cc-b)*w[k];
            a=x-m.nx;b=y-m.ny;
            dx+=(a*p.hc-b*p.hs-a+p.headX)*w[k+1];dy+=(a*p.hs+b*p.hc-b)*w[k+1];
            a=x-m.lx;b=y-m.ly;dx+=(a*p.lc-b*p.ls-a)*w[k+2];dy+=(a*p.ls+b*p.lc-b)*w[k+2];
            a=x-m.lex;b=y-m.ley;dx+=(a*p.elc-b*p.els-a)*w[k+3];dy+=(a*p.els+b*p.elc-b)*w[k+3];
            a=x-m.rx;b=y-m.ry;dx+=(a*p.rc-b*p.rs-a)*w[k+4];dy+=(a*p.rs+b*p.rc-b)*w[k+4];
            a=x-m.rex;b=y-m.rey;dx+=(a*p.erc-b*p.ers-a)*w[k+5];dy+=(a*p.ers+b*p.erc-b)*w[k+5];
            a=x-m.lkx;b=y-m.lky;dx+=(a*p.klc-b*p.kls-a)*w[k+6];dy+=(a*p.kls+b*p.klc-b)*w[k+6];
            a=x-m.rkx;b=y-m.rky;dx+=(a*p.krc-b*p.krs-a)*w[k+7];dy+=(a*p.krs+b*p.krc-b)*w[k+7];
            float torso=patch(x,y,m.px,m.py-66,75,100);
            dx+=(x-m.px)*p.breath*.010f*torso;
            dy-=p.breath*torso;
            float edge=smooth((Math.abs(x-m.px)-34)/37f)*smooth((y-195)/130f);
            dx+=p.cape*edge;
            if(y<95){
                float eye1=patch(x,y,m.e1x,m.e1y,10,8),eye2=patch(x,y,m.e2x,m.e2y,10,8);
                dy-=p.blink*((y-m.e1y)*eye1+(y-m.e2y)*eye2)*.95f;
                dy-=p.brow*(eye1+eye2)*1.9f;
                dy+=p.eyeOpen*((y-m.e1y)*eye1+(y-m.e2y)*eye2)*.8f;
                dx+=p.look*(eye1+eye2)*1.25f;
                if(!m.helmet){
                    float mouth=patch(x,y,m.mx,m.my,12,9);
                    dy+=(y-m.my)*p.mouth*.65f*mouth-p.smile*Math.abs(x-m.mx)*.27f*mouth;
                    dx+=(x-m.mx)*(p.wide*.12f-p.round*.16f)*mouth;
                    float cheek=patch(x,y,m.mx-7,m.my-5,9,8)+patch(x,y,m.mx+7,m.my-5,9,8);
                    dy-=p.cheek*cheek*1.25f;
                }
            }
            out[index]=x+dx;out[index+1]=y+dy;
        }
        float[] deform(Pose p,float left,float top,float sx,float sy){
            for(int i=0;i<POINTS;i++){
                map(rest[i*2],rest[i*2+1],weights,i*8,p,vertices,i*2);
                vertices[i*2]=left+vertices[i*2]*sx;
                vertices[i*2+1]=top+vertices[i*2+1]*sy;
            }
            return vertices;
        }
        void landmark(float x,float y,Pose p,float left,float top,float sx,float sy,float[] out) {
            bind(x,y,wtmp,0);map(x,y,wtmp,0,p,tmp,0);
            out[0]=left+tmp[0]*sx;out[1]=top+tmp[1]*sy;
        }
    }
}
