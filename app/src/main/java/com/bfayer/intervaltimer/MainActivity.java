package com.bfayer.intervaltimer;

import android.Manifest;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG=0xff101820, PANEL=0xff202d39, INK=0xfff6f9fc, MUTED=0xffa9bac8, LIME=0xffc3ff55, ORANGE=0xffffa463, BLUE=0xff65d9ff;
    private LinearLayout root, editor, rows, runPanel;
    private EditText routineName, repeat;
    private TextView clock, phase, detail, next, summary;
    private ProgressBar progress;
    private TextView blockType;
    private FireworksView fireworks;
    private Button pause, go;
    private final ArrayList<IntervalRow> intervals=new ArrayList<>();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String selectedId="";
    private boolean runningView=false;
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout l,View v,int h){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));p.bottomMargin=dp(10);l.addView(v,p);}
    private void weight(LinearLayout l,View v,float w){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,w);p.rightMargin=dp(6);l.addView(v,p);}
    private Button button(String s,int color,int fg,Runnable f){Button b=new Button(this);b.setText(s);b.setTextColor(fg);b.setTextSize(15);b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(bg(color,14));b.setMinHeight(dp(48));b.setPadding(dp(10),dp(8),dp(10),dp(8));b.setOnClickListener(v->f.run());return b;}
    private EditText field(String hint,String val,boolean number){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(16);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setHint(hint);e.setText(val);e.setInputType(number?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setBackground(bg(BG,10));e.setPadding(dp(10),dp(10),dp(10),dp(10));return e;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=col();root.setPadding(dp(20),dp(16),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
        add(root,text("INTERVAL  /  TIMER",27,INK,true),-2);
        editor=col();add(root,editor,-2);buildEditor();
        runPanel=col();add(root,runPanel,-2);buildRun();
        if(state!=null){String draft=state.getString("draft");if(draft!=null)try{load(new JSONObject(draft));}catch(Exception e){}}
        sync();
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},5);
    }
    private void buildEditor(){
        add(editor,text("Build your session",15,MUTED,false),-2);
        LinearLayout tools=row();weight(tools,button("Saved routines",PANEL,INK,()->saved()),1);weight(tools,button("New",PANEL,INK,()->{selectedId="";routineName.setText("");repeat.setText("1");clearRows();append("",0,30,false);append("",0,15,true);}),1);add(editor,tools,-2);
        routineName=field("Routine name (optional)","",false);add(editor,routineName,-2);
        add(editor,text("INTERVALS  ·  MIN / SEC",13,MUTED,true),-2);
        rows=col();add(editor,rows,-2);append("",0,30,false);append("",0,15,true);
        add(editor,button("+ Add interval",PANEL,LIME,()->append("",0,30)),-2);
        LinearLayout rep=row();weight(rep,text("Repeat entire sequence",16,INK,true),3);repeat=field("1","1",true);weight(rep,repeat,1);add(editor,rep,-2);
        go=button("GO  ▶",LIME,BG,()->start());add(editor,go,60);
        add(editor,button("Save routine",PANEL,INK,()->save()),-2);
    }
    private class IntervalRow{
        LinearLayout container;EditText name,min,sec;TextView num;Button workout,cooldown;boolean cool;
        IntervalRow(String n,int m,int s,boolean isCool){
            cool=isCool;
            container=col();container.setPadding(dp(10),dp(10),dp(10),dp(6));container.setBackground(bg(PANEL,14));
            LinearLayout top=row();num=text("",14,LIME,true);weight(top,num,1);name=field("Optional label",n,false);weight(top,name,5);top.addView(button("×",BG,INK,()->{if(intervals.size()>1){intervals.remove(this);rows.removeView(container);renumber();}}));add(container,top,-2);
            LinearLayout types=row();
            workout=button("Workout",BG,INK,()->setCool(false));cooldown=button("Cool Down",BG,INK,()->setCool(true));
            weight(types,workout,1);weight(types,cooldown,1);add(container,types,-2);setCool(isCool);
            LinearLayout times=row();min=field("Min",String.valueOf(m),true);sec=field("Sec",String.valueOf(s),true);weight(times,min,2);weight(times,text("min",13,MUTED,false),1);weight(times,sec,2);weight(times,text("sec",13,MUTED,false),1);
            times.addView(button("↑",BG,INK,()->move(this,-1)));times.addView(button("↓",BG,INK,()->move(this,1)));add(container,times,-2);
        }
        void setCool(boolean value){cool=value;workout.setBackground(bg(cool?BG:LIME,14));workout.setTextColor(cool?MUTED:BG);cooldown.setBackground(bg(cool?BLUE:BG,14));cooldown.setTextColor(cool?BG:MUTED);workout.setSelected(!cool);cooldown.setSelected(cool);}
    }
    private void append(String n,int m,int s){append(n,m,s,false);}
    private void append(String n,int m,int s,boolean cool){IntervalRow r=new IntervalRow(n,m,s,cool);intervals.add(r);add(rows,r.container,-2);renumber();}
    private void clearRows(){intervals.clear();rows.removeAllViews();}
    private void renumber(){for(int i=0;i<intervals.size();i++)intervals.get(i).num.setText(String.format(Locale.US,"%02d",i+1));}
    private void move(IntervalRow r,int d){int i=intervals.indexOf(r),j=i+d;if(j<0||j>=intervals.size())return;Collections.swap(intervals,i,j);rows.removeAllViews();for(IntervalRow x:intervals)add(rows,x.container,-2);renumber();}
    private int parse(EditText e,int fallback){String s=e.getText().toString().trim();return s.isEmpty()?fallback:Integer.parseInt(s);}
    private JSONObject collect() throws Exception{
        JSONObject data=new JSONObject();data.put("id",selectedId);data.put("name",routineName.getText().toString().trim());
        int r=parse(repeat,1);if(r<1||r>999)throw new Exception("Repeats must be 1–999");data.put("rounds",r);
        JSONArray list=new JSONArray();for(IntervalRow x:intervals){
            int m=parse(x.min,0),s=parse(x.sec,0);if(m<0||m>999||s<0||s>59||(m==0&&s==0))throw new Exception("Each interval needs a positive duration; seconds must be 0–59.");
            JSONObject item=new JSONObject();item.put("name",x.name.getText().toString().trim());item.put("seconds",m*60+s);item.put("cool",x.cool);list.put(item);
        }data.put("intervals",list);return data;
    }
    private void load(JSONObject data)throws JSONException{
        selectedId=data.optString("id");routineName.setText(data.optString("name"));repeat.setText(String.valueOf(data.optInt("rounds",1)));clearRows();JSONArray list=data.getJSONArray("intervals");
        for(int i=0;i<list.length();i++){JSONObject item=list.getJSONObject(i);int n=item.getInt("seconds");append(item.optString("name"),n/60,n%60,item.optBoolean("cool",false));}
        if(intervals.isEmpty())append("",0,30);
    }
    private JSONArray library(){try{return new JSONArray(getPreferences(0).getString("routines","[]"));}catch(Exception e){return new JSONArray();}}
    private void persist(JSONArray a){getPreferences(0).edit().putString("routines",a.toString()).apply();}
    private String title(JSONObject d){String n=d.optString("name");return n.isEmpty()?"Untitled routine":n;}
    private void save(){
        try{JSONObject d=collect();if(selectedId.isEmpty())selectedId=UUID.randomUUID().toString();d.put("id",selectedId);JSONArray a=library(),out=new JSONArray();boolean found=false;
            for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);if(x.optString("id").equals(selectedId)){out.put(d);found=true;}else out.put(x);}if(!found)out.put(d);persist(out);toast("Routine saved");
        }catch(Exception e){toast(e.getMessage());}
    }
    private void saved(){
        JSONArray a=library();if(a.length()==0){toast("No saved routines yet");return;}
        String[] names=new String[a.length()];for(int i=0;i<a.length();i++){JSONObject d=a.optJSONObject(i);names[i]=title(d)+"  ·  "+d.optJSONArray("intervals").length()+" intervals";}
        new AlertDialog.Builder(this).setTitle("Saved routines").setItems(names,(dialog,which)->{
            JSONObject d=a.optJSONObject(which);
            new AlertDialog.Builder(this).setTitle(title(d)).setItems(new String[]{"Load routine","Duplicate routine","Delete routine"},(dd,action)->{
                try{if(action==0)load(d);else if(action==1){load(d);selectedId="";routineName.setText(title(d)+" copy");}else new AlertDialog.Builder(this).setMessage("Delete this saved routine?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(z,k)->{JSONArray out=new JSONArray();for(int i=0;i<a.length();i++)if(i!=which)out.put(a.optJSONObject(i));persist(out);if(selectedId.equals(d.optString("id")))selectedId="";}).show();}catch(Exception e){toast("Could not load routine");}
            }).show();
        }).setNegativeButton("Close",null).show();
    }
    private void toast(String s){Toast.makeText(this,s==null?"Invalid routine":s,Toast.LENGTH_SHORT).show();}
    private void start(){
        try{JSONObject d=collect();JSONArray a=d.getJSONArray("intervals");int[] s=new int[a.length()];String[] l=new String[s.length];boolean[] c=new boolean[s.length];
            for(int i=0;i<s.length;i++){s[i]=a.getJSONObject(i).getInt("seconds");l[i]=a.getJSONObject(i).optString("name");c[i]=a.getJSONObject(i).optBoolean("cool",false);}
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);root.clearFocus();
            Intent in=new Intent(this,TimerService.class).setAction(TimerService.START).putExtra("seconds",s).putExtra("labels",l).putExtra("cool",c).putExtra("rounds",d.getInt("rounds")).putExtra("routine",title(d));
            TimerService.finished=false;startForegroundService(in);
        }catch(Exception e){toast(e.getMessage());}
    }
    private void buildRun(){
        detail=text("",17,MUTED,true);detail.setGravity(Gravity.CENTER);add(runPanel,detail,60);
        blockType=text("",15,LIME,true);blockType.setGravity(Gravity.CENTER);add(runPanel,blockType,-2);
        phase=text("",30,LIME,true);phase.setGravity(Gravity.CENTER);add(runPanel,phase,-2);
        clock=text("00:00",72,INK,true);clock.setGravity(Gravity.CENTER);clock.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);add(runPanel,clock,140);
        fireworks=new FireworksView(this);fireworks.setContentDescription("Animated celebratory fireworks");add(runPanel,fireworks,260);fireworks.setVisibility(View.GONE);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(LIME));add(runPanel,progress,12);
        next=text("",16,MUTED,false);next.setGravity(Gravity.CENTER);add(runPanel,next,70);
        pause=button("Pause",LIME,BG,()->{if(TimerService.finished){TimerService.finished=false;getSystemService(NotificationManager.class).cancel(1);sync();}else send(TimerService.TOGGLE);});add(runPanel,pause,60);
        add(runPanel,button("Stop / edit routine",PANEL,INK,()->{TimerService.finished=false;send(TimerService.STOP);getSystemService(NotificationManager.class).cancel(1);}),-2);
    }
    private void send(String a){startService(new Intent(this,TimerService.class).setAction(a));}
    private void sync(){
        boolean show=TimerService.active||TimerService.finished;
        if(show!=runningView||editor.getVisibility()!=(show?View.GONE:View.VISIBLE)){
            runningView=show;editor.setVisibility(show?View.GONE:View.VISIBLE);runPanel.setVisibility(show?View.VISIBLE:View.GONE);
        }else runPanel.setVisibility(show?View.VISIBLE:View.GONE);
        if(!show){fireworks.setVisibility(View.GONE);return;}
        boolean done=TimerService.finished;int accent=TimerService.cool[TimerService.index]?BLUE:LIME;
        boolean newlyFinished=done&&fireworks.getVisibility()!=View.VISIBLE;
        blockType.setVisibility(done?View.GONE:View.VISIBLE);blockType.setText(TimerService.type(TimerService.index).toUpperCase(Locale.US));blockType.setTextColor(accent);
        clock.setVisibility(done?View.GONE:View.VISIBLE);progress.setVisibility(done?View.GONE:View.VISIBLE);
        fireworks.setVisibility(done?View.VISIBLE:View.GONE);if(newlyFinished)fireworks.start();
        phase.setText(done?"FINISHED":TimerService.label());phase.setTextColor(done?LIME:TimerService.paused?ORANGE:accent);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        clock.setText(done?"00:00":TimerService.format(TimerService.displaySeconds()));
        detail.setText(TimerService.routine+"  ·  Round "+(TimerService.round+1)+"/"+TimerService.rounds+"  ·  "+(TimerService.index+1)+"/"+TimerService.seconds.length);
        int i=TimerService.index+1;boolean last=i==TimerService.seconds.length&&TimerService.round+1==TimerService.rounds;i%=TimerService.seconds.length;
        String n=TimerService.labels[i];if(n.trim().isEmpty())n=TimerService.type(i);else n=TimerService.type(i)+" • "+n;
        next.setText(done?"Nice work. Routine complete!":TimerService.paused?"PAUSED":last?"Next: finish":"Next: "+n+"  ·  "+TimerService.format(TimerService.seconds[i]));
        progress.setProgress(done?1000:1000-(int)Math.min(1000,TimerService.left()*1000/(TimerService.seconds[TimerService.index]*1000L)));
        pause.setText(done?"Done":TimerService.paused?"Resume":"Pause");
    }
    private final Runnable refresh=new Runnable(){public void run(){sync();handler.postDelayed(this,100);}};
    @Override protected void onResume(){super.onResume();handler.post(refresh);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);try{b.putString("draft",collect().toString());}catch(Exception e){}}
}
