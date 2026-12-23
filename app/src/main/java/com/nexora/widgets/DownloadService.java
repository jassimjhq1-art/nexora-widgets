package com.nexora.widgets;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;

public final class DownloadService extends Service {
 private static final String CHANNEL="nexora_downloads";
 private static final int ID=4208;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final DownloadEngine engine=DownloadEngine.INSTANCE;
 private boolean active=false;
 private long started=0;
 private final Runnable tick=new Runnable(){@Override public void run(){
  if(!active)return;
  DownloadEngine.Pending job=DownloadEngine.pending(DownloadService.this);
  if(engine.autoRetry&&!engine.busy&&job!=null)engine.autoResume(DownloadService.this);
  if(!engine.downloading&&!engine.autoRetry&&SystemClock.elapsedRealtime()-started>1500){
   if(job==null&&engine.progress==100)finishNotice();
   stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return;
  }
  try{getSystemService(NotificationManager.class).notify(ID,notification(false));}catch(SecurityException ignored){}
  handler.postDelayed(this,1000);
 }};
 static void begin(Context c){try{androidx.core.content.ContextCompat.startForegroundService(c,new Intent(c,DownloadService.class));}catch(RuntimeException ignored){}}
 @Override public void onCreate(){super.onCreate();NotificationChannel channel=new NotificationChannel(CHANNEL,"تنزيلات Nexora",NotificationManager.IMPORTANCE_LOW);channel.setDescription("حالة التحميل والاستئناف التلقائي");getSystemService(NotificationManager.class).createNotificationChannel(channel);}
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&"pause".equals(intent.getAction()))engine.cancel();
  started=SystemClock.elapsedRealtime();active=true;
  if(Build.VERSION.SDK_INT>=29)startForeground(ID,notification(false),ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
  else startForeground(ID,notification(false));
  handler.removeCallbacks(tick);handler.post(tick);return START_NOT_STICKY;
 }
 private Notification notification(boolean done){
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,DownloadActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent pause=PendingIntent.getService(this,1,new Intent(this,DownloadService.class).setAction("pause"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  DownloadEngine.Pending p=DownloadEngine.pending(this);
  String title=done?"اكتمل التنزيل":p==null?"Nexora Download":p.title;
  String msg=engine.status+(engine.speed.isEmpty()?"":" · "+engine.speed);
  Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(done?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_sys_download).setContentTitle(title).setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg)).setContentIntent(open).setVisibility(Notification.VISIBILITY_PRIVATE).setOnlyAlertOnce(true).setOngoing(!done).setAutoCancel(done);
  if(!done)b.setProgress(100,Math.max(0,Math.min(99,engine.progress)),engine.progress<0||engine.autoRetry).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"إيقاف مؤقت",pause).build());
  return b.build();
 }
 private void finishNotice(){try{getSystemService(NotificationManager.class).notify(ID+1,notification(true));}catch(SecurityException ignored){}}
 @Override public void onTimeout(int startId,int fgsType){engine.cancel();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
 @Override public void onDestroy(){active=false;handler.removeCallbacks(tick);super.onDestroy();}
 @Override public IBinder onBind(Intent intent){return null;}
}
