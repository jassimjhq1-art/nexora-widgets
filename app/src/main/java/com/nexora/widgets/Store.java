package com.nexora.widgets;
import android.content.*;
final class Store {
 static final String[] TYPES={"ساعة","التاريخ","البطارية","الطقس","ملاحظات","المهام","عد تنازلي","التخزين","اقتباس","اختصار تطبيق","لوحة يومية"};
 static final String[] THEMES={"لافندر","محيط","غابة","رملي","ليلي"};
 static final int[] BG={R.drawable.bg_lavender,R.drawable.bg_ocean,R.drawable.bg_forest,R.drawable.bg_sand,R.drawable.bg_ink};
 static final int[] COLORS={0xff292440,0xff14394b,0xff193b33,0xfff2e4cf,0xff171b25};
 static final int[] ACCENT={0xffd2c4ff,0xff83d9fb,0xff99e8c7,0xff755638,0xffb5a7ff};
 static android.content.SharedPreferences p(Context c){return c.getSharedPreferences("widgets",0);}
 static String key(int id,String k){return id+":"+k;}
 static int type(Context c,int id){return Math.max(0,Math.min(10,p(c).getInt(key(id,"type"),0)));}
 static int theme(Context c,int id){return Math.max(0,Math.min(4,p(c).getInt(key(id,"theme"),0)));}
 static String get(Context c,int id,String k,String def){return p(c).getString(key(id,k),def);}
 static void save(Context c,int id,int type,int theme,String content,String date,String pkg,int size){p(c).edit().putInt(key(id,"type"),type).putInt(key(id,"theme"),theme).putString(key(id,"content"),content).putString(key(id,"date"),date).putString(key(id,"pkg"),pkg).putInt(key(id,"size"),size).apply();}
 static void clear(Context c,int id){android.content.SharedPreferences.Editor e=p(c).edit();for(String k:p(c).getAll().keySet())if(k.startsWith(id+":"))e.remove(k);e.apply();}
}