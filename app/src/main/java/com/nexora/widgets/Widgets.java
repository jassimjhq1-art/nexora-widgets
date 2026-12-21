package com.nexora.widgets;
import android.app.*; import android.appwidget.*; import android.content.*; import android.os.*; import android.view.View; import android.widget.*; import java.text.*; import java.time.*; import java.time.temporal.ChronoUnit; import java.util.*;
public class Widgets extends AppWidgetProvider {
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)render(c,id);boolean needs=false;for(int id:ids)if(Store.type(c,id)==3)needs=true;if(needs){PendingResult result=goAsync();new Thread(()->{try{Weather.refresh(c);for(int id:ids)render(c,id);}catch(Exception ignored){}finally{result.finish();}}).start();}}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle b){render(c,id);}
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)Store.clear(c,id);}
 static void all(Context c){for(int id:AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,Widgets.class)))render(c,id);}
 static int battery(Context c){Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(i==null)return -1;int l=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),s=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);return l<0||s<=0?-1:Math.round(100f*l/s);}
 static String day(){return new SimpleDateFormat("EEEE، d MMM",new Locale("ar")).format(new Date());}
 static String[] data(Context c,int id,int t){String content=Store.get(c,id,"content","");int b=battery(c);switch(t){
 case 0:return new String[]{"",day()};
 case 1:return new String[]{new SimpleDateFormat("dd",Locale.US).format(new Date()),day()};
 case 2:return new String[]{b<0?"—":b+"%","مستوى البطارية · آخر تحديث"};
 case 3:long age=System.currentTimeMillis()-Store.p(c).getLong("weatherAt",0);return new String[]{Store.p(c).getString("weather","—"),Store.p(c).getString("weatherDetail","اضغط لتحديث الطقس")+(age>3600000&&age<86400000*365L?" · قديم":"")};
 case 4:return new String[]{content.isEmpty()?"ملاحظتي":content,"اضغط للتعديل"};
 case 5:String[] items=content.isEmpty()?new String[0]:content.split("\\n");int done=0;String next="لا توجد مهام";for(String line:items)if(line.startsWith("✓"))done++;else if(next.equals("لا توجد مهام"))next=line;return new String[]{done+" / "+items.length,done==items.length&&items.length>0?"أكملت كل المهام":next};
 case 6:try{long n=ChronoUnit.DAYS.between(LocalDate.now(),LocalDate.parse(Store.get(c,id,"date","")));return new String[]{n<0?"انتهى":n==0?"اليوم":n+" يوم",content.isEmpty()?"موعدي القادم":content};}catch(Exception e){return new String[]{"—","حدد تاريخًا"};}
 case 7:StatFs s=new StatFs(Environment.getDataDirectory().getPath());long total=s.getTotalBytes(),free=s.getAvailableBytes();return new String[]{String.format(Locale.US,"%.1f GB",free/1e9),"متاح من "+Math.round(total/1e9)+" GB"};
 case 8:return new String[]{content.isEmpty()?"خطوة صغيرة كل يوم.":content,"رسالة اليوم"};
 case 9:return new String[]{content.isEmpty()?"تطبيقاتي":content,"اضغط للفتح"};
 default:return new String[]{"",day()+" · "+(b<0?"—":b+"%")};}}
 static RemoteViews appearance(Context c,int t,int theme,int font,int style,int size,String[] d,int progress){
 RemoteViews v=new RemoteViews(c.getPackageName(),Store.LAYOUTS[font][style]);
 v.setInt(R.id.root,"setBackgroundResource",Store.BG[theme]);
 int fg=Store.foreground(theme),accent=Store.ACCENT[theme];
 v.setTextColor(R.id.heading,accent);v.setTextColor(R.id.clock,fg);v.setTextColor(R.id.value,fg);v.setTextColor(R.id.detail,accent);
 v.setTextViewText(R.id.heading,Store.TYPES[t]);boolean clock=t==0||t==10;
 v.setViewVisibility(R.id.clock,clock?View.VISIBLE:View.GONE);v.setViewVisibility(R.id.value,clock?View.GONE:View.VISIBLE);
 v.setTextViewText(R.id.value,d[0]);v.setTextViewText(R.id.detail,d[1]);
 int sz=Math.max(16,Math.min(58,size+(style==3?5:0)));
 v.setTextViewTextSize(R.id.value,android.util.TypedValue.COMPLEX_UNIT_SP,t==4||t==8?Math.max(14,sz-9):sz);
 v.setTextViewTextSize(R.id.clock,android.util.TypedValue.COMPLEX_UNIT_SP,sz+2);
 v.setViewVisibility(R.id.progress,progress>=0?View.VISIBLE:View.GONE);if(progress>=0)v.setProgressBar(R.id.progress,100,progress,false);
 return v;}
 static int progress(Context c,int t,String content){if(t==2)return battery(c);if(t!=5)return -1;String[] lines=content.isEmpty()?new String[0]:content.split("\\n");int done=0;for(String line:lines)if(line.startsWith("✓"))done++;return lines.length==0?0:done*100/lines.length;}
 static void render(Context c,int id){int t=Store.type(c,id),theme=Store.theme(c,id),font=Store.font(c,id),style=Store.style(c,id),size=Store.p(c).getInt(Store.key(id,"size"),30);
 Bundle options=AppWidgetManager.getInstance(c).getAppWidgetOptions(id);int width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,150),height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,100);
 if(width>0&&(t==0||t==1||t==2||t==3||t==10))size=Math.min(size,Math.max(18,(int)((width-22)/3.2f)));
 if(height>0&&height<100)size=Math.min(size,25);
 RemoteViews v=appearance(c,t,theme,font,style,size,data(c,id,t),progress(c,t,Store.get(c,id,"content","")));
 Intent launch=null;if(t==9){String pkg=Store.get(c,id,"pkg","");if(!pkg.isEmpty())launch=c.getPackageManager().getLaunchIntentForPackage(pkg);}if(launch==null){launch=new Intent(c,ConfigureActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("edit",true);}launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);v.setOnClickPendingIntent(R.id.root,PendingIntent.getActivity(c,id,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));AppWidgetManager.getInstance(c).updateAppWidget(id,v);}
}