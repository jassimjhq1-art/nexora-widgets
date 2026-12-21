package com.nexora.widgets;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.widget.TextView;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.CustomCredential;
import androidx.credentials.Credential;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.ClearCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import java.security.MessageDigest;
import java.util.Locale;

public final class GoogleAccountActivity extends Ui {
 private CredentialManager manager;
 private CancellationSignal requestSignal;
 private static final String WEB_CLIENT_ID="47354108219-ub0utie8lkft8offt5v33b8mi2okb3cf.apps.googleusercontent.com";
 private TextView result;
 private String selectedAccount="";
 private boolean busy=false;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);manager=CredentialManager.create(this);page();
  title("حساب Google","تسجيل الدخول الرسمي · Android Credential Manager");
  add(root,text("هذا الحساب للتعريف بك داخل Nexora فقط. لا يفتح الفيديوهات المقيدة ولا يعطي التطبيق جلسة YouTube أو إذن تنزيل.",14,MUTED,false),12);
  add(root,text("اختر حسابك من نافذة Google الرسمية. لا تحتاج إدخال أي معرّف أو كلمة مرور داخل Nexora.",14,MUTED,false),10);
  result=text("لم يتم اختيار حساب",15,TEXT,true);add(root,result,16);
  add(root,button("متابعة باستخدام Google",this::signIn,true),12);
  add(root,button("إزالة اختيار الحساب",this::signOut,false),8);
  add(root,button("معلومات تشخيص تسجيل الدخول",()->{String info="Package: "+getPackageName()+"\nSHA-1: "+sha1();new android.app.AlertDialog.Builder(this).setTitle("معلومات المطور").setMessage(info).setPositiveButton("نسخ",(d,w)->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Signing information",info));toast("تم النسخ");}).setNegativeButton("إغلاق",null).show();},false),8);
  add(root,button("رجوع",this::finish,false),8);
 }
 private void signIn(){
  if(busy)return;
  String id=WEB_CLIENT_ID;
  try{
   GetSignInWithGoogleOption option=new GetSignInWithGoogleOption.Builder(id).build();
   GetCredentialRequest req=new GetCredentialRequest.Builder().addCredentialOption(option).build();
   requestSignal=new CancellationSignal();busy=true;result.setText("جاري فتح اختيار الحساب الرسمي…");
   manager.getCredentialAsync(this,req,requestSignal,androidx.core.content.ContextCompat.getMainExecutor(this),new CredentialManagerCallback<GetCredentialResponse,GetCredentialException>(){
    @Override public void onResult(GetCredentialResponse response){
     busy=false;if(isDestroyed())return;
     try{Credential c=response.getCredential();
      if(!(c instanceof CustomCredential)||!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType()))throw new IllegalStateException();
      GoogleIdTokenCredential profile=GoogleIdTokenCredential.createFrom(c.getData());
      selectedAccount=profile.getDisplayName()==null?profile.getId():profile.getDisplayName()+" · "+profile.getId();
      result.setText("الحساب المختار لهذه الجلسة: "+selectedAccount+"\nلا توجد مصادقة خادم أو صلاحيات YouTube إضافية.");
     }catch(Exception ex){result.setText("تعذر قراءة الحساب المختار");}
    }
    @Override public void onError(GetCredentialException ex){busy=false;if(!isDestroyed())result.setText("لم يكتمل اختيار الحساب. إذا تكرر الخطأ، تواصل مع مطور Nexora للتحقق من إعدادات Google.");}
   });
  }catch(Exception ex){busy=false;result.setText("تعذر بدء تسجيل الدخول. تحقق من اتصالك وحاول مرة أخرى.");}
 }
 private void signOut(){
  if(busy)return;selectedAccount="";result.setText("لم يتم اختيار حساب");
  manager.clearCredentialStateAsync(new ClearCredentialStateRequest(),null,androidx.core.content.ContextCompat.getMainExecutor(this),new CredentialManagerCallback<Void,ClearCredentialException>(){
   @Override public void onResult(Void ignored){}
   @Override public void onError(ClearCredentialException ignored){}
  });
 }
 @SuppressWarnings("deprecation")
 private String sha1(){try{
  PackageManager pm=getPackageManager();Signature[] signatures;
  if(Build.VERSION.SDK_INT>=28){PackageInfo info=pm.getPackageInfo(getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);signatures=info.signingInfo.getApkContentsSigners();}
  else signatures=pm.getPackageInfo(getPackageName(),PackageManager.GET_SIGNATURES).signatures;
  byte[] digest=MessageDigest.getInstance("SHA-1").digest(signatures[0].toByteArray());StringBuilder out=new StringBuilder();
  for(byte v:digest){if(out.length()>0)out.append(':');out.append(String.format(Locale.US,"%02X",v&255));}return out.toString();
 }catch(Exception e){return "غير متاح";}}
 @Override protected void onDestroy(){if(requestSignal!=null)requestSignal.cancel();super.onDestroy();}
}
