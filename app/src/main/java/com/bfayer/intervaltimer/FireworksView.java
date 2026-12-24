package com.bfayer.intervaltimer;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

public class FireworksView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private long start=0;
    private final int[] colors={0xffc3ff55,0xff65d9ff,0xffffa463,0xfff786c9,0xfff6f9fc};
    private final float[] cx={.24f,.72f,.5f,.12f,.86f,.38f,.65f};
    private final float[] cy={.26f,.38f,.16f,.64f,.69f,.74f,.57f};
    public FireworksView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
    public void start(){start=SystemClock.elapsedRealtime();invalidate();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);if(start==0)return;
        float w=getWidth(),h=getHeight(),unit=Math.min(w,h);
        float t=(SystemClock.elapsedRealtime()-start)/1000f;
        boolean still=t>=8f;
        Random random=new Random(51);
        for(int i=0;i<cx.length;i++){
            float phase=still?.65f:((t-i*.32f)%2.2f+2.2f)%2.2f/2.2f;
            float x=cx[i]*w,y=cy[i]*h;
            float radius=unit*(.16f+random.nextFloat()*.13f);
            for(int j=0;j<24;j++){
                double angle=2*Math.PI*j/24+random.nextFloat()*.15;
                float speed=.6f+random.nextFloat()*.4f;
                float growth=(float)(1-Math.pow(1-phase,2));
                float r=radius*growth*speed;
                float xx=x+(float)Math.cos(angle)*r,yy=y+(float)Math.sin(angle)*r+unit*.09f*phase*phase;
                float trail=radius*.16f*(1-phase)+unit*.012f;
                p.setColor(colors[(i+j/8)%colors.length]);p.setAlpha((int)(255*Math.max(.12f,1-phase)));
                p.setStrokeWidth(unit*.009f);p.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(xx-(float)Math.cos(angle)*trail,yy-(float)Math.sin(angle)*trail,xx,yy,p);
                p.setAlpha((int)(255*Math.max(.2f,1-phase)));c.drawCircle(xx,yy,unit*.006f,p);
            }
        }
        if(!still&&isShown())postInvalidateOnAnimation();
    }
}