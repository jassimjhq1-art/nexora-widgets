package com.nexora.widgets;
import android.content.*;
final class Store {
 static final String[] TYPES={"ساعة","التاريخ","البطارية","الطقس","ملاحظات","المهام","عد تنازلي","التخزين","اقتباس","اختصار تطبيق","لوحة يومية"};
 static final String[] THEMES={"لافندر","محيط","غابة","رملي","ليلي","Aurora","Sunset","Glass","Neon","Rose","Gold","Ice","OLED","Paper","Transparent","Electric"};
 static final int[] BG={R.drawable.bg_lavender,R.drawable.bg_ocean,R.drawable.bg_forest,R.drawable.bg_sand,R.drawable.bg_ink,R.drawable.bg_aurora,R.drawable.bg_sunset,R.drawable.bg_glass,R.drawable.bg_neon,R.drawable.bg_rose,R.drawable.bg_gold,R.drawable.bg_ice,R.drawable.bg_mono,R.drawable.bg_paper,R.drawable.bg_clear,R.drawable.bg_electric};
 static final int[] COLORS={0xff292440,0xff14394B,0xff193B33,0xffF2E4CF,0xff171B25,0xff15112F,0xff572344,0xA630354E,0xff061B18,0xffFFE8F1,0xff211A0E,0xffDDEFFF,0xff000000,0xffFFFDF8,0x00000000,0xff161447};
 static final int[] ACCENT={0xffD2C4FF,0xff83D9FB,0xff99E8C7,0xff755638,0xffB5A7FF,0xffB8F5F1,0xffFFE3B6,0xffE4E8FF,0xff4BFFBC,0xff722349,0xffFFD88A,0xff214C70,0xffC0C0C0,0xff6B6659,0xffFFFFFF,0xffD9D4FF};
 static final String[] FONTS={"Thin","Heavy","Serif","Digital","Condensed","Cairo","Noto Kufi","Noto Naskh"};
 static final String[] STYLES={"كلاسيكي","وسطي","Editorial","Bold"};
 static final int[][] LAYOUTS={{R.layout.widget_f0_s0,R.layout.widget_f0_s1,R.layout.widget_f0_s2,R.layout.widget_f0_s3},{R.layout.widget_f1_s0,R.layout.widget_f1_s1,R.layout.widget_f1_s2,R.layout.widget_f1_s3},{R.layout.widget_f2_s0,R.layout.widget_f2_s1,R.layout.widget_f2_s2,R.layout.widget_f2_s3},{R.layout.widget_f3_s0,R.layout.widget_f3_s1,R.layout.widget_f3_s2,R.layout.widget_f3_s3},{R.layout.widget_f4_s0,R.layout.widget_f4_s1,R.layout.widget_f4_s2,R.layout.widget_f4_s3},{R.layout.widget_f5_s0,R.layout.widget_f5_s1,R.layout.widget_f5_s2,R.layout.widget_f5_s3},{R.layout.widget_f6_s0,R.layout.widget_f6_s1,R.layout.widget_f6_s2,R.layout.widget_f6_s3},{R.layout.widget_f7_s0,R.layout.widget_f7_s1,R.layout.widget_f7_s2,R.layout.widget_f7_s3}};
 static boolean light(int t){return t==3||t==9||t==11||t==13;}
 static int foreground(int t){return light(t)?0xff29232a:0xffffffff;}
 static int font(Context c,int id){return Math.max(0,Math.min(FONTS.length-1,p(c).getInt(key(id,"font"),0)));}
 static int style(Context c,int id){return Math.max(0,Math.min(STYLES.length-1,p(c).getInt(key(id,"style"),0)));}
 static void appearance(Context c,int id,int f,int s){p(c).edit().putInt(key(id,"font"),f).putInt(key(id,"style"),s).apply();}
 static android.content.SharedPreferences p(Context c){return c.getSharedPreferences("widgets",0);}
 static String key(int id,String k){return id+":"+k;}
 static int type(Context c,int id){return Math.max(0,Math.min(10,p(c).getInt(key(id,"type"),0)));}
 static int theme(Context c,int id){return Math.max(0,Math.min(THEMES.length-1,p(c).getInt(key(id,"theme"),0)));}
 static String get(Context c,int id,String k,String def){return p(c).getString(key(id,k),def);}
 static void save(Context c,int id,int type,int theme,String content,String date,String pkg,int size){p(c).edit().putInt(key(id,"type"),type).putInt(key(id,"theme"),theme).putString(key(id,"content"),content).putString(key(id,"date"),date).putString(key(id,"pkg"),pkg).putInt(key(id,"size"),size).apply();}
 static void clear(Context c,int id){android.content.SharedPreferences.Editor e=p(c).edit();for(String k:p(c).getAll().keySet())if(k.startsWith(id+":"))e.remove(k);e.apply();}
}