package com.nexora.widgets;
import android.app.*;import android.graphics.Color;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.os.*;import android.view.*;import android.widget.*;
class Ui extends Activity {
 final int BACK=0xff10121c,SURFACE=0xff1d2030,TEXT=0xfff6f3ff,MUTED=0xffa7aac0,ACCENT=0xffb5a7ff;
 LinearLayout root; int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BACK);getWindow().setNavigationBarColor(BACK);}
 void page(){ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(BACK);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(20),dp(20),dp(32));if(Build.VERSION.SDK_INT>=35){sc.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets ins=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(ins.left,ins.top,ins.right,ins.bottom);return i;});}sc.addView(root);setContentView(sc);}
 GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
 void add(LinearLayout l,View v,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);l.addView(v,p);}
 void label(String s){add(root,text(s,14,MUTED,true),18);}
 void title(String s,String sub){add(root,text(s,30,TEXT,true),8);add(root,text(sub,14,MUTED,false),7);}
 LinearLayout panel(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(16),dp(16),dp(16),dp(16));l.setBackground(bg(SURFACE,22));return l;}
 TextView button(String s,Runnable r,boolean primary){TextView t=text(s,15,primary?BACK:TEXT,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(14),dp(14),dp(14),dp(14));t.setBackground(bg(primary?ACCENT:SURFACE,18));t.setOnClickListener(v->r.run());return t;}
 EditText field(String hint,String value){EditText e=new EditText(this);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setHint(hint);e.setText(value);e.setTextSize(16);e.setPadding(dp(12),dp(12),dp(12),dp(12));e.setBackground(bg(SURFACE,14));return e;}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}