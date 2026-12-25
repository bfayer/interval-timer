package com.bfayer.shaketree;
import android.app.Activity;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.webkit.WebView;

public class MainActivity extends Activity implements SensorEventListener {
 private WebView view;
 private SensorManager sensors;
 private Sensor accelerometer;
 private long lastImpulse=0, lastMotion=0;
 private boolean armed=true;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  view=new WebView(this);
  view.getSettings().setJavaScriptEnabled(true);
  view.getSettings().setAllowFileAccess(false);
  view.setOverScrollMode(2);
  setContentView(view);
  view.loadUrl("file:///android_asset/index.html");
  sensors=(SensorManager)getSystemService(SENSOR_SERVICE);
  if(sensors!=null) accelerometer=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
 }
 @Override protected void onResume(){
  super.onResume();view.onResume();
  lastImpulse=0;lastMotion=0;armed=true;
  if(accelerometer!=null)sensors.registerListener(this,accelerometer,SensorManager.SENSOR_DELAY_GAME);
 }
 @Override protected void onPause(){
  if(sensors!=null)sensors.unregisterListener(this);
  view.onPause();super.onPause();
 }
 @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
 @Override public void onSensorChanged(SensorEvent e){
  if(e.sensor.getType()!=Sensor.TYPE_ACCELEROMETER)return;
  long now=e.timestamp/1000000L;
  float x=e.values[0],y=e.values[1],z=e.values[2];
  double g=Math.sqrt(x*x+y*y+z*z)/SensorManager.GRAVITY_EARTH;
  if(g>1.55||g<0.55){
   if(now-lastMotion>450){armed=true;lastImpulse=0;}
   lastMotion=now;
  }else if(now-lastMotion>450){armed=true;lastImpulse=0;}
  if(!armed||g<1.9)return;
  if(lastImpulse!=0&&now-lastImpulse>=55&&now-lastImpulse<=650){
   armed=false;lastImpulse=0;
   view.evaluateJavascript("if(window.shakeTree)window.shakeTree();",null);
  }else if(lastImpulse==0||now-lastImpulse>650){lastImpulse=now;}
 }
}
