package com.nexora.widgets;
import android.appwidget.*;import android.content.*;
public class PinReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);if(id<0)return;Store.save(c,id,i.getIntExtra("type",0),i.getIntExtra("theme",0),i.getStringExtra("content"),i.getStringExtra("date"),i.getStringExtra("pkg"),i.getIntExtra("size",30));Store.appearance(c,id,Math.max(0,Math.min(Store.FONTS.length-1,i.getIntExtra("font",0))),Math.max(0,Math.min(Store.STYLES.length-1,i.getIntExtra("style",0))));Widgets.render(c,id);}
}