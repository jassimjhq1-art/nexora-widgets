package com.nexora.widgets;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class DownloadActivity extends Ui {
 final DownloadEngine engine=DownloadEngine.INSTANCE;
 final Handler handler=new Handler(Looper.getMainLooper());
 EditText url;TextView status,analyze,download,cancel,videoTitle,details;ProgressBar bar;LinearLayout options;DownloadEngine.Result shown;DownloadEngine.Choice selected;
 int screen=0,seen=-1;String input="";
 final Runnable tick=new Runnable(){public void run(){if(screen==0)refresh();else if(screen==1&&seen!=engine.revision){seen=engine.revision;historyPage();}handler.postDelayed(this,350);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);if(b!=null)input=b.getString("input","");receive(getIntent());home();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);receive(i);home();}
 @Override protected void onStart(){super.onStart();handler.post(tick);}
 @Override protected void onStop(){handler.removeCallbacks(tick);super.onStop();}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("input",url==null?input:url.getText().toString());}
 void receive(Intent i){if(Intent.ACTION_SEND.equals(i.getAction())){String s=i.getStringExtra(Intent.EXTRA_TEXT);if(s!=null)input=s;}}
 void capture(){if(url!=null)input=url.getText().toString();}
 void nav(){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);String[] labels={"الرئيسية","التنزيلات","الإعدادات"};for(int n=0;n<3;n++){final int j=n;TextView v=button(labels[n],()->{capture();if(j==0)home();else if(j==1)historyPage();else settings();},screen==n);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),0,dp(2),0);row.addView(v,p);}add(root,row,8);}
 void home(){screen=0;page();nav();add(root,text("NEXORA   /   DOWNLOAD",12,ACCENT,true),22);title("كل فيديوهاتك، في مكان واحد.","نزّل المحتوى المتاح لك بالجودة التي تختارها.");
  LinearLayout hero=panel();GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff2f2855,0xff142b43});gradient.setCornerRadius(dp(24));hero.setBackground(gradient);
  add(hero,text("YOUTUBE   ·   INSTAGRAM   ·   TIKTOK",11,0xffd5cfff,true),0);add(hero,text("↓  رابط واحد. كل الجودات المتاحة.",21,TEXT,true),12);
  url=field("https://…",input);url.setSingleLine(true);url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);url.setSelectAllOnFocus(false);url.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);add(hero,url,16);
  add(hero,button("لصق الرابط",()->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData data=cm.getPrimaryClip();if(data==null||data.getItemCount()==0){toast("الحافظة فارغة");return;}url.setText(data.getItemAt(0).coerceToText(this));},false),7);
  analyze=button("تحليل الرابط واختيار الجودة",()->{try{String link=DownloadEngine.validated(url.getText().toString());input=link;engine.analyze(this,link);refresh();}catch(Exception e){toast(e.getMessage());}},true);add(hero,analyze,9);add(root,hero,18);
  label("حالة التنزيل");status=text("",14,MUTED,false);add(root,status,8);bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);add(root,bar,8);cancel=button("إلغاء التنزيل",engine::cancel,false);add(root,cancel,8);
  details=button("تفاصيل الخطأ / نسخ",()->{String d=engine.diagnostic;if(d.isEmpty())return;new AlertDialog.Builder(this).setTitle("تفاصيل الخطأ").setMessage(d).setPositiveButton("نسخ",(dialog,which)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Nexora diagnostic",d));toast("تم نسخ التفاصيل");}).setNegativeButton("إغلاق",null).show();},false);add(root,details,8);
  options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);add(root,options,12);shown=null;selected=null;refresh();
  add(root,text("استخدم التطبيق فقط لفيديوهاتك أو المحتوى الذي يسمح صاحبه بتنزيله. لا يدعم تجاوز DRM أو الحسابات الخاصة. أبقِ التطبيق مفتوحًا حتى يكتمل التنزيل.",12,MUTED,false),20);
 }
 void refresh(){if(status==null||screen!=0)return;status.setText(engine.status);if(details!=null)details.setVisibility(!engine.busy&&!engine.diagnostic.isEmpty()?View.VISIBLE:View.GONE);bar.setVisibility(engine.busy||engine.progress>=0?View.VISIBLE:View.GONE);bar.setIndeterminate(engine.progress<0);if(engine.progress>=0)bar.setProgress(engine.progress);analyze.setEnabled(!engine.busy);analyze.setAlpha(engine.busy?0.5f:1f);cancel.setVisibility(engine.busy&&engine.downloading?View.VISIBLE:View.GONE);DownloadEngine.Result r=engine.result;if(r!=shown){shown=r;selected=r==null?null:r.options.get(0);showOptions();}if(download!=null){download.setEnabled(!engine.busy&&selected!=null);download.setAlpha(engine.busy?0.5f:1f);}}
 void showOptions(){options.removeAllViews();download=null;if(shown==null)return;LinearLayout card=panel();add(card,text(shown.platform+"  /  الفيديو",12,ACCENT,true),0);videoTitle=text(shown.title,20,TEXT,true);videoTitle.setMaxLines(3);add(card,videoTitle,6);add(card,text("الجودات المكتشفة من الرابط",13,MUTED,true),14);RadioGroup group=new RadioGroup(this);group.setOrientation(LinearLayout.VERTICAL);int first=View.NO_ID;for(DownloadEngine.Choice c:shown.options){RadioButton radio=new RadioButton(this);radio.setId(View.generateViewId());if(first==View.NO_ID)first=radio.getId();radio.setText(c.label);radio.setTextColor(TEXT);radio.setTextSize(14);radio.setPadding(dp(3),dp(7),dp(3),dp(7));radio.setOnClickListener(v->selected=c);group.addView(radio);}group.check(first);add(card,group,4);download=button("تنزيل بالجودة المختارة",()->{if(selected!=null){try{String current=DownloadEngine.validated(url.getText().toString());if(!shown.url.equals(current)){toast("حلّل الرابط الجديد أولًا");return;}engine.download(this,shown,selected);refresh();}catch(Exception e){toast("تحقق من الرابط");}}},true);add(card,download,12);add(options,card,0);}
 void historyPage(){screen=1;seen=engine.revision;page();nav();title("التنزيلات","ملفاتك المحفوظة على الجهاز");if(engine.busy)add(root,text(engine.status,14,ACCENT,true),12);JSONArray list=DownloadEngine.history(this);if(list.length()==0)add(root,text("ما في تنزيلات مكتملة للحين.",16,MUTED,false),24);for(int i=0;i<list.length();i++){JSONObject item=list.optJSONObject(i);if(item==null)continue;LinearLayout card=panel();TextView title=text(item.optString("title"),17,TEXT,true);title.setMaxLines(2);add(card,title,0);add(card,text(item.optString("quality")+" · "+String.format(Locale.US,"%.1f MB",item.optLong("size")/1048576.0),12,MUTED,false),6);add(card,button("تشغيل / فتح الملف",()->open(item,false),true),10);add(card,button("مشاركة الملف",()->open(item,true),false),6);add(root,card,10);}}
 void open(JSONObject item,boolean share){try{Uri u=Uri.parse(item.getString("uri"));String mime=item.getString("mime");Intent intent;if(share){intent=new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,u);intent.setClipData(ClipData.newRawUri("video",u));}else intent=new Intent(Intent.ACTION_VIEW).setDataAndType(u,mime);intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(intent,share?"مشاركة":"فتح الفيديو"));}catch(Exception e){toast("الملف غير متوفر أو لا يوجد تطبيق لفتحه");}}
 void settings(){screen=2;page();nav();title("الإعدادات","Nexora Download · "+BuildConfig.VERSION_NAME);add(root,button("تحديث التطبيق من الداخل",()->startActivity(new Intent(this,MainActivity.class).putExtra("openUpdates",true)),true),18);add(root,button("الويدجتات السابقة",()->startActivity(new Intent(this,MainActivity.class)),false),10);add(root,text("المجلد: Download/Nexora على Android 10 فما فوق. على الأجهزة الأقدم تُحفظ الملفات في مجلد التطبيق.",14,MUTED,false),20);add(root,text("محرك التنزيل: yt-dlp / youtubedl-android 0.18.1 + FFmpeg. قد تمنع المنصات تنزيل بعض الروابط أو تغييرها في أي وقت.",13,MUTED,false),10);}
}
