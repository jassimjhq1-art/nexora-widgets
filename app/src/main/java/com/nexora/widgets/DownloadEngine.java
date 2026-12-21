package com.nexora.widgets;

import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoInfo;
import com.yausername.youtubedl_android.mapper.VideoFormat;
import com.yausername.ffmpeg.FFmpeg;
import java.io.*;
import java.util.*;
import org.json.*;
import kotlin.Unit;

final class DownloadEngine {
 static final DownloadEngine INSTANCE=new DownloadEngine();
 static final class Choice {
  final String label, selector; final boolean audio;
  Choice(String label,String selector,boolean audio){this.label=label;this.selector=selector;this.audio=audio;}
 }
 static final class Result {
  final String title,url,platform; final List<Choice> options;
  Result(String t,String u,String p,List<Choice> o){title=t;url=u;platform=p;options=Collections.unmodifiableList(o);}
 }
 volatile Result result;
 volatile String status="ألصق رابط الفيديو للبدء", processId="";
 volatile int progress=-1, revision=0;
 volatile String diagnostic="", speed="", lastLink="";
 volatile boolean ageRestricted=false;
 static int fragments(Context c){int n=c.getSharedPreferences("downloads",0).getInt("fragments",4);return n==8?8:n==1?1:4;}
 volatile boolean busy=false,downloading=false,cancelled=false;
 private boolean initialized=false;
 private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 static String validated(String input){
  String u=input.trim();java.util.regex.Matcher m=java.util.regex.Pattern.compile("https://[^\\s<>\"']+",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(u);
  if(m.find())u=m.group();else throw new IllegalArgumentException("ألصق رابط HTTPS صحيح");
  Uri uri=Uri.parse(u);String host=uri.getHost();
  if(!"https".equalsIgnoreCase(uri.getScheme())||host==null||uri.getUserInfo()!=null||(uri.getPort()!=-1&&uri.getPort()!=443))throw new IllegalArgumentException("رابط غير صالح");
  host=host.toLowerCase(Locale.US);String path=uri.getPath()==null?"":uri.getPath();
  if(host.equals("youtu.be")){if(path.length()<2)throw new IllegalArgumentException("رابط فيديو غير صالح");}
  else if(site(host,"youtube.com")){if(!(path.equals("/watch")&&uri.getQueryParameter("v")!=null||path.startsWith("/shorts/")||path.startsWith("/live/")||path.startsWith("/embed/")))throw new IllegalArgumentException("اختر رابط فيديو واحد، وليس قناة أو قائمة");}
  else if(site(host,"instagram.com")){if(!(path.startsWith("/reel/")||path.startsWith("/reels/")||path.startsWith("/p/")||path.startsWith("/tv/")))throw new IllegalArgumentException("اختر رابط Reel أو منشور عام");}
  else if(site(host,"tiktok.com")){if(path.length()<2||(!host.equals("vm.tiktok.com")&&!host.equals("vt.tiktok.com")&&!path.contains("/video/")&&!path.startsWith("/t/")))throw new IllegalArgumentException("اختر رابط فيديو TikTok");}
  else throw new IllegalArgumentException("المنصات المدعومة: YouTube وInstagram وTikTok");
  return u;
 }
 static boolean site(String host,String domain){return host.equals(domain)||host.endsWith("."+domain);}
 static String platform(String u){String h=Uri.parse(u).getHost().toLowerCase(Locale.US);return h.equals("youtu.be")||site(h,"youtube.com")?"YouTube":site(h,"instagram.com")?"Instagram":"TikTok";}
 private static final String ENGINE_VERSION="2026.12.12";
 private void init(Context c)throws Exception{if(!initialized){installBundledEngine(c);YoutubeDL.getInstance().init(c);FFmpeg.getInstance().init(c);initialized=true;}}
 private static void installBundledEngine(Context c)throws IOException{
  File dir=new File(c.getNoBackupFilesDir(),"youtubedl-android/yt-dlp");
  File target=new File(dir,"yt-dlp");
  SharedPreferences prefs=c.getSharedPreferences("engine",0);
  if(target.isFile()&&target.length()>0&&ENGINE_VERSION.equals(prefs.getString("bundledVersion","")))return;
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create engine directory");
  File tmp=File.createTempFile("engine-",".tmp",dir);
  try{try(InputStream in=c.getAssets().open("engine/yt-dlp");FileOutputStream out=new FileOutputStream(tmp)){
   byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.getFD().sync();}
   if(tmp.length()<100000)throw new IOException("Incomplete bundled engine");
   java.nio.file.Files.move(tmp.toPath(),target.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);
   prefs.edit().putString("bundledVersion",ENGINE_VERSION).apply();
  }finally{tmp.delete();}
 }
 private YoutubeDLRequest request(String url){return new YoutubeDLRequest(url).addOption("--no-playlist").addOption("--socket-timeout","20").addOption("--retries","2");}
 static boolean present(String s){return s!=null&&!s.isEmpty()&&!"none".equals(s);}
 static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9_.-]{1,100}");}
 static int resolution(VideoFormat f){int h=f.getHeight(),w=f.getWidth();return h>0&&w>0?Math.min(h,w):h;}
 static int score(VideoFormat f){return ("mp4".equals(f.getExt())?1000000:0)+(f.getVcodec()!=null&&f.getVcodec().startsWith("avc")?100000:0)+Math.min(50000,f.getTbr());}
 synchronized boolean analyze(Context context,String url){
  if(busy)return false;Context c=context.getApplicationContext();busy=true;downloading=false;cancelled=false;diagnostic="";speed="";ageRestricted=false;lastLink=url;result=null;progress=-1;status="جاري تحليل الرابط…";revision++;
  worker.execute(()->{try{init(c);VideoInfo info=YoutubeDL.getInstance().getInfo(request(url));if(cancelled)return;
   ArrayList<Choice> choices=new ArrayList<>();TreeMap<Integer,List<VideoFormat>> best=new TreeMap<>(Collections.reverseOrder());boolean hasAudio=false;
   if(info.getFormats()!=null)for(VideoFormat f:info.getFormats()){if(present(f.getAcodec()))hasAudio=true;if(!present(f.getVcodec())||!validId(f.getFormatId())||resolution(f)<=0)continue;best.computeIfAbsent(resolution(f),k->new ArrayList<>()).add(f);}
   if(!best.isEmpty()||info.getHeight()>0)choices.add(new Choice("أعلى جودة متوفرة","bv*+ba/b",false));
   for(Map.Entry<Integer,List<VideoFormat>> e:best.entrySet()){
    List<VideoFormat> candidates=e.getValue();candidates.sort((x,y)->Integer.compare(score(y)+(present(y.getAcodec())?2000000:0),score(x)+(present(x.getAcodec())?2000000:0)));
    VideoFormat f=candidates.get(0);LinkedHashSet<String> selectors=new LinkedHashSet<>();
    for(VideoFormat candidate:candidates){String id=candidate.getFormatId();if(present(candidate.getAcodec()))selectors.add(id);else if(hasAudio){selectors.add(id+"+ba[ext=m4a]");selectors.add(id+"+ba");}}
    if(selectors.isEmpty())continue;String sel=String.join("/",selectors);
    String tag=e.getKey()+"p"+(e.getKey()>=2160?" · 4K":e.getKey()>=1440?" · 2K":e.getKey()>=1080?" · Full HD":e.getKey()>=720?" · HD":"");
    if(f.getWidth()>0&&f.getHeight()>0)tag+="  ("+f.getWidth()+"×"+f.getHeight()+")";
    choices.add(new Choice(tag,sel,false));}
   if(hasAudio)choices.add(new Choice("صوت فقط · M4A","ba/b",true));
   if(choices.isEmpty())throw new IOException("لم يتم العثور على صيغة فيديو قابلة للتنزيل");
   result=new Result(info.getTitle()==null?"فيديو":info.getTitle(),url,platform(url),choices);status="تم التحليل · اختر الجودة";progress=-1;
  }catch(Exception e){status=cancelled?"تم الإلغاء":recordError(e,"تحليل الرابط");}finally{busy=false;revision++;}});
  return true;
 }
 synchronized boolean download(Context context,Result r,Choice choice){
  if(busy||r==null||choice==null)return false;
  Context c=context.getApplicationContext();busy=true;downloading=true;cancelled=false;diagnostic="";speed="";ageRestricted=false;lastLink=r.url;progress=0;status="جاري تجهيز التنزيل…";processId="nexora-"+UUID.randomUUID();final String pid=processId;revision++;
  worker.execute(()->{File dir=new File(c.getCacheDir(),pid);try{
   init(c);if(cancelled)return;if(!dir.mkdirs()&&!dir.isDirectory())throw new IOException("تعذر إنشاء مجلد التنزيل");
   YoutubeDLRequest q=request(r.url).addOption("-f",choice.selector).addOption("-o",new File(dir,"media.%(ext)s").getAbsolutePath()).addOption("--no-mtime").addOption("--newline").addOption("--fragment-retries","3").addOption("--concurrent-fragments",Integer.toString(fragments(c)));
   if(choice.audio)q.addOption("-x").addOption("--audio-format","m4a");else q.addOption("--merge-output-format","mp4/mkv");
   YoutubeDL.getInstance().execute(q,pid,(Float percent,Long eta,String line)->{if(percent!=null&&percent>=0)progress=Math.max(0,Math.min(99,percent.intValue()));if(line!=null){java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?i)([0-9]+(?:\\.[0-9]+)?\\s*[KMGT]?i?B/s)").matcher(line);if(m.find())speed=m.group(1);}status=line!=null&&line.contains("[Merger]")?"جاري دمج الصوت والفيديو":("جاري التنزيل · "+Math.max(0,progress)+"%"+(eta!=null&&eta>=0?" · "+eta+" ث":""));return Unit.INSTANCE;});
   if(cancelled)return;File[] outputs=dir.listFiles(f->f.isFile()&&f.getName().matches("media\\.(mp4|mkv|webm|mov|m4a|mp3|aac|opus|ogg|flac|wav|3gp)"));
   if(outputs==null||outputs.length!=1||outputs[0].length()==0)throw new IOException("لم يتم العثور على ملف مكتمل");
   status="جاري الحفظ في الهاتف…";File output=outputs[0];String ext=output.getName().substring(output.getName().lastIndexOf('.')+1);String name=filename(r.title,ext);String mime=mime(ext);
   Uri uri=save(c,output,name,mime);remember(c,r.title,choice.label,uri.toString(),mime,output.length());progress=100;status="اكتمل التنزيل · "+name;
  }catch(Exception e){status=cancelled?"تم إلغاء التنزيل":recordError(e,"تنزيل الملف");progress=-1;}
  finally{File[] tmp=dir.listFiles();if(tmp!=null)for(File f:tmp)f.delete();dir.delete();if(cancelled){status="تم الإلغاء";progress=-1;}processId="";downloading=false;busy=false;revision++;}});
  return true;
 }
 void cancel(){if(!busy||!downloading)return;cancelled=true;status="جاري الإلغاء…";String id=processId;if(!id.isEmpty())new Thread(()->{try{YoutubeDL.getInstance().destroyProcessById(id);}catch(Exception ignored){}}).start();}
 static String filename(String title,String ext){String safe=title.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim();if(safe.isEmpty())safe="Nexora";if(safe.length()>85)safe=safe.substring(0,85);return safe+"-"+System.currentTimeMillis()+"."+ext;}
 static String mime(String ext){switch(ext){case "m4a":return "audio/mp4";case "mp3":return "audio/mpeg";case "aac":return "audio/aac";case "opus":case "ogg":return "audio/ogg";case "flac":return "audio/flac";case "wav":return "audio/wav";case "mkv":return "video/x-matroska";case "webm":return "video/webm";case "mov":return "video/quicktime";case "3gp":return "video/3gpp";default:return "video/mp4";}}
 static Uri save(Context c,File f,String name,String mime)throws IOException{
  if(Build.VERSION.SDK_INT>=29){ContentResolver resolver=c.getContentResolver();ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);values.put(MediaStore.MediaColumns.MIME_TYPE,mime);values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/Nexora");values.put(MediaStore.MediaColumns.IS_PENDING,1);
   Uri out=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(out==null)throw new IOException("تعذر إنشاء الملف");
   try{try(OutputStream os=resolver.openOutputStream(out)){if(os==null)throw new IOException("تعذر فتح الملف");copy(f,os);}ContentValues ready=new ContentValues();ready.put(MediaStore.MediaColumns.IS_PENDING,0);resolver.update(out,ready,null,null);return out;}catch(Exception e){resolver.delete(out,null,null);throw new IOException("تعذر حفظ الملف",e);}
  }
  File base=c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);File dir=base!=null?new File(base,"Nexora"):new File(c.getFilesDir(),"media");if(!dir.mkdirs()&&!dir.isDirectory())throw new IOException("تعذر إنشاء المجلد");File dest=new File(dir,name);try(FileOutputStream os=new FileOutputStream(dest)){copy(f,os);}return FileProvider.getUriForFile(c,"com.nexora.widgets.media",dest);
 }
 static void copy(File f,OutputStream out)throws IOException{try(InputStream in=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
 String recordError(Exception e,String stage){
  String msg=e.getMessage();if(msg==null||msg.trim().isEmpty())msg=e.getClass().getSimpleName();
  String clean=msg.replaceAll("(?i)https?://[^\\s<>\"']+","[URL]").replaceAll("(?i)(cookie|authorization|token|password)\\s*[:=]\\s*[^\\r\\n]+","$1=[hidden]");
  StringBuilder relevant=new StringBuilder();for(String line:clean.split("\\r?\\n"))if(line.toLowerCase(Locale.US).contains("error")||line.toLowerCase(Locale.US).contains("warning"))relevant.append(line.trim()).append('\n');
  String info=relevant.length()>0?relevant.toString():clean;
  if(info.length()>2400)info=info.substring(info.length()-2400);
  diagnostic=stage+" · Nexora "+BuildConfig.VERSION_NAME+" · yt-dlp "+ENGINE_VERSION+"\n"+info;
  String s=msg.toLowerCase(Locale.US);
  if(s.contains("sign in to confirm your age")||s.contains("age-restricted")||s.contains("age restricted")){ageRestricted=true;return "هذا الفيديو يتطلب تحقق العمر من YouTube. افتحه في التطبيق الرسمي.";} 
  if(s.contains("drm"))return "الفيديو محمي بـ DRM ولا يمكن تنزيله عبر التطبيق.";
  if(s.contains("private video")||s.contains("login")||s.contains("sign in")||s.contains("sign-in")||s.contains("authentication"))return "المنصة تطلب تسجيل الدخول أو إذنًا للوصول. استخدم طريقة التنزيل الرسمية.";
  if(s.contains("403")||s.contains("forbidden"))return "الخادم رفض طلب تنزيل الملف (HTTP 403). افتح تفاصيل الخطأ لمعرفة السبب.";
  if(s.contains("429")||s.contains("too many requests"))return "الخادم يحد من الطلبات مؤقتًا (429). حاول لاحقًا.";
  if(s.contains("requested format")||s.contains("no video formats")||s.contains("format is not available"))return "الصيغة المختارة لم تعد متاحة. أعد تحليل الرابط واختر جودة متوفرة.";
  if(s.contains("timed out")||s.contains("timeout")||s.contains("network is unreachable")||s.contains("connection reset"))return "تعذر الاتصال أثناء العملية. تحقق من الشبكة وأعد المحاولة.";
  if(s.contains("no space left")||s.contains("enospc"))return "مساحة التخزين غير كافية.";
  if(s.contains("ffmpeg")||s.contains("ffprobe"))return "مشكلة في معالجة الصوت والفيديو. افتح تفاصيل الخطأ.";
  if(s.contains("404")||s.contains("not available"))return "الملف أو الفيديو غير متاح حاليًا. افتح تفاصيل الخطأ.";
  return "تعذر "+stage+". افتح تفاصيل الخطأ لمعرفة السبب.";
 }
 static JSONArray history(Context c){try{return new JSONArray(c.getSharedPreferences("downloads",0).getString("history","[]"));}catch(Exception e){return new JSONArray();}}
 static synchronized void remember(Context c,String t,String q,String uri,String mime,long size){JSONArray old=history(c),all=new JSONArray();try{JSONObject x=new JSONObject();x.put("title",t);x.put("quality",q);x.put("uri",uri);x.put("mime",mime);x.put("size",size);all.put(x);for(int i=0;i<Math.min(old.length(),199);i++)all.put(old.get(i));c.getSharedPreferences("downloads",0).edit().putString("history",all.toString()).apply();}catch(Exception ignored){}}
}
