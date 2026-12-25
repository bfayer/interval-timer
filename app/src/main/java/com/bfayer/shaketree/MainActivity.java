package com.bfayer.shaketree;
import android.webkit.WebView;
public class MainActivity extends android.app.Activity {
 WebView view;
 public void onCreate(android.os.Bundle state){
 super.onCreate(state);
 view=new WebView(this);
 view.getSettings().setJavaScriptEnabled(true);
 view.getSettings().setAllowFileAccess(false);
 view.setOverScrollMode(2);
 setContentView(view);
 view.loadUrl("file:///android_asset/index.html");
 }
 protected void onPause(){view.onPause();super.onPause();}
 protected void onResume(){super.onResume();view.onResume();}
}