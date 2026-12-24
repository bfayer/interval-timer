package com.bfayer.intervaltimer;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import java.util.Locale;

public class TimerService extends Service {
    public static final String START="start", TOGGLE="toggle", STOP="stop";
    static boolean active=false, paused=false, finished=false;
    static int index=0, round=0, rounds=1;
    static int[] seconds={};
    static String[] labels={};
    static boolean[] cool={};
    static String routine="";
    static long end=0, remaining=0;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock lock;
    private ToneGenerator tone;
    private long shown=-1;
    private int lastCue=-1;
    private long longToneUntil=0;
    static long left(){return paused?remaining:Math.max(0,end-SystemClock.elapsedRealtime());}
    static int displaySeconds(){return (int)((left()+999)/1000);}
    static String format(int n){return String.format(Locale.US,"%02d:%02d",n/60,n%60);}
    static String type(int i){return cool.length>i&&cool[i]?"Cool Down":"Workout";}
    static String label(){return labels.length>index&&!labels[index].trim().isEmpty()?labels[index]:"Interval "+(index+1);}
    @Override public void onCreate(){
        super.onCreate();
        NotificationChannel c=new NotificationChannel("timer","Active timer",NotificationManager.IMPORTANCE_LOW);
        c.setSound(null,null);getSystemService(NotificationManager.class).createNotificationChannel(c);
        lock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"intervaltimer:run");
        lock.setReferenceCounted(false);
        try{tone=new ToneGenerator(AudioManager.STREAM_MUSIC,100);}catch(Exception e){}
    }
    private void countdownBeep(){if(tone!=null&&SystemClock.elapsedRealtime()>=longToneUntil)tone.startTone(ToneGenerator.TONE_DTMF_2,120);}
    private void transitionBeep(){longToneUntil=SystemClock.elapsedRealtime()+1000;if(tone!=null)tone.startTone(ToneGenerator.TONE_DTMF_6,1000);}
    private PendingIntent action(String a,int id){return PendingIntent.getService(this,id,new Intent(this,TimerService.class).setAction(a),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,"timer").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
           .setContentTitle(finished?"Finished":type(index)+"  •  "+format(displaySeconds()))
           .setContentText(finished?routine:label()+"  •  Round "+(round+1)+"/"+rounds+"  •  Interval "+(index+1)+"/"+seconds.length+(paused?"  •  Paused":""))
           .setContentIntent(open).setOnlyAlertOnce(true).setOngoing(active).setVisibility(Notification.VISIBILITY_PUBLIC);
        if(active){b.addAction(new Notification.Action.Builder(null,paused?"Resume":"Pause",action(TOGGLE,1)).build());
          b.addAction(new Notification.Action.Builder(null,"Stop",action(STOP,2)).build());}
        return b.build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null){stopSelf();return START_NOT_STICKY;}
        String a=intent.getAction();
        if(START.equals(a)){
            int[] s=intent.getIntArrayExtra("seconds");String[] l=intent.getStringArrayExtra("labels");
            if(s==null||l==null||s.length==0||s.length!=l.length){stopSelf();return START_NOT_STICKY;}
            for(int n:s)if(n<=0){stopSelf();return START_NOT_STICKY;}
            handler.removeCallbacksAndMessages(null);seconds=s;labels=l;boolean[] c=intent.getBooleanArrayExtra("cool");cool=c!=null&&c.length==s.length?c:new boolean[s.length];lastCue=-1;longToneUntil=0;rounds=Math.max(1,intent.getIntExtra("rounds",1));
            routine=intent.getStringExtra("routine");if(routine==null)routine="Routine";
            index=round=0;active=true;paused=finished=false;
            end=SystemClock.elapsedRealtime()+seconds[0]*1000L;
            startForeground(1,notification());if(!lock.isHeld())lock.acquire();if(seconds[0]>3)countdownBeep();shown=-1;handler.post(tick);
        }else if(TOGGLE.equals(a)&&active){
            if(paused){end=SystemClock.elapsedRealtime()+remaining;paused=false;if(!lock.isHeld())lock.acquire();handler.removeCallbacks(tick);handler.post(tick);}
            else{remaining=left();paused=true;if(tone!=null)tone.stopTone();longToneUntil=0;if(lock.isHeld())lock.release();}
            getSystemService(NotificationManager.class).notify(1,notification());
        }else if(STOP.equals(a)){active=paused=finished=false;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
        else if(!active){stopSelf();}
        return START_NOT_STICKY;
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(!active)return;
        if(!paused){
            long now=SystemClock.elapsedRealtime();
            while(now>=end){
                index++;
                if(index>=seconds.length){index=0;round++;}
                if(round>=rounds){
                    active=false;finished=true;paused=false;round=rounds-1;index=seconds.length-1;transitionBeep();
                    stopForeground(STOP_FOREGROUND_DETACH);
                    getSystemService(NotificationManager.class).notify(1,notification());
                    handler.postDelayed(()->stopSelf(),1150);return;
                }
                end+=seconds[index]*1000L;transitionBeep();shown=-1;lastCue=-1;
            }
            int n=displaySeconds();if(n>=1&&n<=3&&lastCue!=n){lastCue=n;countdownBeep();}
            if(n!=shown){shown=n;getSystemService(NotificationManager.class).notify(1,notification());}
        }
        handler.postDelayed(this,100);
    }};
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);if(lock!=null&&lock.isHeld())lock.release();if(tone!=null)tone.release();active=false;paused=false;super.onDestroy();}
}
