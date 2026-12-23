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
import com.yausername.aria2c.Aria2c;
import java.io.*;
import java.util.*;
import org.json.*;
import kotlin.Unit;

final class DownloadEngine {
 static final DownloadEngine INSTANCE=new DownloadEngine();
 static final class Choice {
  final String label, selector; final boolean audio; final long bytes; final boolean estimated;
  Choice(String label,String selector,boolean audio,long bytes,boolean estimated){this.label=label;this.selector=selector;this.audio=audio;this.bytes=bytes;this.estimated=estimated;}
  String sizeText(){return bytes<=0?"الحجم غير متاح":(estimated?"≈ ":"")+formatBytes(bytes);}
  String display(){return label+"  ·  "+sizeText();}
 }
 static final class Result {
  final String title,url,platform,thumbnail; final List<Choice> options;
  Result(String t,String u,String p,String image,List<Choice> o){title=t;url=u;platform=p;thumbnail=image==null?"":image;options=Collections.unmodifiableList(o);}
 }
 volatile Result result;
 volatile String status="ألصق رابط الفيديو للبدء", processId="";
 volatile int progress=-1, revision=0;
 volatile String diagnostic="", speed="", lastLink="";
 volatile boolean ageRestricted=false, autoRetry=false;
 volatile long retryAt=0;
 private int retryCount=0;
 private volatile String cachedJson="",cachedUrl="";
 private volatile long cachedAt=0;
 private static final long CACHE_MS=120000L;
 void warm(Context context){Context c=context.getApplicationContext();worker.execute(()->{try{init(c);}catch(Exception ignored){}});}
 static boolean transientNetwork(Exception ex){String s=String.valueOf(ex.getMessage()).toLowerCase(Locale.US);return s.contains("no address associated")||s.contains("name resolution")||s.contains("name or service not known")||s.contains("timed out")||s.contains("timeout")||s.contains("connection reset")||s.contains("network is unreachable")||s.contains("connection refused")||s.contains("remote end closed")||s.contains("unable to resolve")||s.contains("temporary failure");}
 private void scheduleRetry(){autoRetry=true;retryAt=android.os.SystemClock.elapsedRealtime()+Math.min(30000,2000L*(1L<<Math.min(4,retryCount++)));}
 synchronized boolean autoResume(Context c){if(busy||!autoRetry||!online(c)||android.os.SystemClock.elapsedRealtime()<retryAt)return false;Pending p=pending(c);if(p==null){autoRetry=false;return false;}return runJob(c,p,true);}
 void invalidateCache(){cachedJson="";cachedUrl="";cachedAt=0;}

 static int fragments(Context c){int n=c.getSharedPreferences("downloads",0).getInt("fragments",16);return n==1||n==4||n==8||n==16?n:16;}
 private boolean ariaReady=false;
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
 private void init(Context c)throws Exception{if(!initialized){YoutubeSession.cleanup(c);installBundledEngine(c);YoutubeDL.getInstance().init(c);FFmpeg.getInstance().init(c);try{Aria2c.getInstance().init(c);ariaReady=new File(c.getApplicationInfo().nativeLibraryDir,"libaria2c.so").isFile();}catch(Exception|LinkageError ignored){ariaReady=false;}initialized=true;}}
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
 private YoutubeDLRequest request(String url,File session){YoutubeDLRequest q=new YoutubeDLRequest(url).addOption("--no-playlist").addOption("--socket-timeout","20").addOption("--retries","2");if(session!=null)q.addOption("--cookies",session.getAbsolutePath());return q;}
 static boolean present(String s){return s!=null&&!s.isEmpty()&&!"none".equals(s);}
 static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9_.-]{1,100}");}
 static int resolution(VideoFormat f){int h=f.getHeight(),w=f.getWidth();return h>0&&w>0?Math.min(h,w):h;}
 static int score(VideoFormat f){return ("mp4".equals(f.getExt())?1000000:0)+(f.getVcodec()!=null&&f.getVcodec().startsWith("avc")?100000:0)+Math.min(50000,f.getTbr());}
 static int audioScore(VideoFormat f){return ("m4a".equals(f.getExt())?1000000:0)+Math.max(f.getAbr(),f.getTbr());}
 static long bytesFor(VideoFormat f,int duration){if(f==null)return -1;if(f.getFileSize()>0)return f.getFileSize();if(f.getFileSizeApproximate()>0)return f.getFileSizeApproximate();int rate=f.getTbr()>0?f.getTbr():f.getAbr();return rate>0&&duration>0?Math.round(rate*125.0*duration):-1;}
 static String formatBytes(long n){if(n>=1073741824L)return String.format(Locale.US,"%.2f GB",n/1073741824.0);return String.format(Locale.US,"%.1f MB",n/1048576.0);}
 static final class Pending {
  final String id,title,url,thumbnail;final Choice choice;final int percent;
  Pending(String id,String title,String url,String thumbnail,Choice choice,int percent){this.id=id;this.title=title;this.url=url;this.thumbnail=thumbnail;this.choice=choice;this.percent=percent;}
 }
 static android.content.SharedPreferences jobs(Context c){return c.getSharedPreferences("pending_download",0);}
 static Pending pending(Context c){try{JSONObject j=new JSONObject(jobs(c).getString("job",""));String id=j.getString("id");if(!id.matches("[0-9a-f-]{36}"))return null;return new Pending(id,j.getString("title"),validated(j.getString("url")),j.optString("thumbnail"),new Choice(j.getString("label"),j.getString("selector"),j.getBoolean("audio"),j.optLong("bytes",-1),j.optBoolean("estimated",true)),j.optInt("percent",0));}catch(Exception ex){return null;}}
 static boolean persist(Context c,Pending p,int percent){try{JSONObject j=new JSONObject();j.put("id",p.id);j.put("title",p.title);j.put("url",p.url);j.put("thumbnail",p.thumbnail);j.put("label",p.choice.label);j.put("selector",p.choice.selector);j.put("audio",p.choice.audio);j.put("bytes",p.choice.bytes);j.put("estimated",p.choice.estimated);j.put("percent",Math.max(0,Math.min(99,percent)));return jobs(c).edit().putString("job",j.toString()).commit();}catch(Exception ex){return false;}}
 static File jobDir(Context c,Pending p){return new File(new File(c.getNoBackupFilesDir(),"partial-downloads"),p.id);}

 private boolean selectAria(File dir,boolean resume,int connections)throws IOException{
  // Keep the same downloader across retries: native and aria2 have different partial-file layouts.
  File mode=new File(dir,"transfer-engine");
  if(mode.isFile()){
   try(BufferedReader reader=new BufferedReader(new FileReader(mode))){
    String saved=reader.readLine();
    if("aria2".equals(saved)){if(!ariaReady)throw new IOException("محرك aria2 غير متاح لاستكمال هذا الملف");return true;}
    return false;
   }
  }
  File[] existing=dir.listFiles();
  boolean use=ariaReady&&connections>1&&existing!=null&&existing.length==0;
  // Older versions have no marker. Preserve any existing native fragments.
  try(FileOutputStream out=new FileOutputStream(mode)){out.write((use?"aria2\n":"native\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();}
  return use;
 }
 static final java.util.regex.Pattern NATIVE_SPEED=java.util.regex.Pattern.compile("(?i)([0-9]+(?:\\.[0-9]+)?\\s*[KMGT]?i?B/s)");
 static final java.util.regex.Pattern ARIA_SPEED=java.util.regex.Pattern.compile("(?i)\\bDL:\\s*([0-9]+(?:\\.[0-9]+)?\\s*[KMGT]?i?B)(?:/s)?");
 static final java.util.regex.Pattern ARIA_ETA=java.util.regex.Pattern.compile("ETA:(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?");
 static long ariaEta(String line,long fallback){
  java.util.regex.Matcher m=ARIA_ETA.matcher(line);if(!m.find())return fallback;
  try{return (m.group(1)==null?0:Long.parseLong(m.group(1))*3600)+(m.group(2)==null?0:Long.parseLong(m.group(2))*60)+(m.group(3)==null?0:Long.parseLong(m.group(3)));}catch(NumberFormatException ex){return fallback;}
 }
 static void deleteTree(File dir){File[] list=dir.listFiles();if(list!=null)for(File f:list)deleteTree(f);dir.delete();}
 static long diskBytes(File dir){if(dir.isFile())return dir.length();long n=0;File[] list=dir.listFiles();if(list!=null)for(File f:list)n+=diskBytes(f);return n;}
 static boolean online(Context c){android.net.ConnectivityManager cm=(android.net.ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);if(cm==null)return true;android.net.Network n=cm.getActiveNetwork();android.net.NetworkCapabilities caps=n==null?null:cm.getNetworkCapabilities(n);return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);}
 synchronized boolean discard(Context context){if(busy)return false;autoRetry=false;Pending p=pending(context);if(p==null)return false;if(!jobs(context).edit().remove("job").commit())return false;deleteTree(jobDir(context,p));progress=-1;status="تم حذف التحميل غير المكتمل";diagnostic="";revision++;return true;}
 synchronized boolean resume(Context context){Pending p=pending(context);if(busy||p==null)return false;retryCount=0;return runJob(context,p,true);}
 synchronized boolean analyze(Context context,String url){
  if(busy)return false;Context c=context.getApplicationContext();busy=true;downloading=false;cancelled=false;diagnostic="";speed="";ageRestricted=false;lastLink=url;result=null;progress=-1;status="جاري تحليل الرابط…";revision++;
  worker.execute(()->{File session=null;try{init(c);session=YoutubeSession.openForRequest(c,url);VideoInfo info;
   if(session==null){
    long now=android.os.SystemClock.elapsedRealtime();String raw=cachedUrl.equals(url)&&now-cachedAt<CACHE_MS?cachedJson:"";
    if(raw.isEmpty()){raw=YoutubeDL.getInstance().execute(request(url,null).addOption("--dump-json"),null,null).getOut();}
    info=YoutubeDL.getInstance().getObjectMapper().readValue(raw,VideoInfo.class);
    if(raw.length()<6000000){cachedJson=raw;cachedUrl=url;cachedAt=now;}else invalidateCache();
   }else{invalidateCache();info=YoutubeDL.getInstance().getInfo(request(url,session));}
   if(cancelled)return;
   ArrayList<Choice> choices=new ArrayList<>();TreeMap<Integer,List<VideoFormat>> best=new TreeMap<>(Collections.reverseOrder());VideoFormat audio=null;
   if(info.getFormats()!=null)for(VideoFormat f:info.getFormats()){
    if(!validId(f.getFormatId()))continue;
    if(present(f.getAcodec())&&!present(f.getVcodec())){if(audio==null||audioScore(f)>audioScore(audio))audio=f;}
    if(!present(f.getVcodec())||resolution(f)<=0)continue;
    best.computeIfAbsent(resolution(f),k->new ArrayList<>()).add(f);
   }
   final VideoFormat audioTrack=audio;int duration=info.getDuration();
   for(Map.Entry<Integer,List<VideoFormat>> row:best.entrySet()){
    List<VideoFormat> candidates=row.getValue();candidates.sort((x,y)->Integer.compare(score(y)+(present(y.getAcodec())?2000000:0),score(x)+(present(x.getAcodec())?2000000:0)));
    VideoFormat f=null;for(VideoFormat candidate:candidates){if(present(candidate.getAcodec())||audioTrack!=null){f=candidate;break;}}
    if(f==null)continue;boolean merge=!present(f.getAcodec());
    String sel=f.getFormatId()+(merge?"+"+audioTrack.getFormatId():"");
    long size=bytesFor(f,duration),audioSize=merge?bytesFor(audioTrack,duration):0;
    if(size<=0||(merge&&audioSize<=0))size=-1;else size+=audioSize;
    boolean estimate=merge||f.getFileSize()<=0;
    String tag=row.getKey()+"p"+(row.getKey()>=2160?" · 4K":row.getKey()>=1440?" · 2K":row.getKey()>=1080?" · Full HD":row.getKey()>=720?" · HD":"");
    if(f.getWidth()>0&&f.getHeight()>0)tag+=" ("+f.getWidth()+"×"+f.getHeight()+")";
    choices.add(new Choice(tag,sel,false,size,estimate));
   }
   if(choices.isEmpty()&&validId(info.getFormatId())&&info.getHeight()>0){long n=info.getFileSize()>0?info.getFileSize():info.getFileSizeApproximate();choices.add(new Choice(info.getHeight()+"p",info.getFormatId(),false,n,info.getFileSize()<=0));}
   if(!choices.isEmpty()){Choice top=choices.get(0);choices.add(0,new Choice("أعلى جودة متوفرة",top.selector,false,top.bytes,top.estimated));}
   if(audioTrack!=null)choices.add(new Choice("صوت فقط · M4A",audioTrack.getFormatId(),true,bytesFor(audioTrack,duration),!"m4a".equals(audioTrack.getExt())||audioTrack.getFileSize()<=0));
   else if(info.getFormats()!=null){for(VideoFormat f:info.getFormats()){if(validId(f.getFormatId())&&present(f.getAcodec())){choices.add(new Choice("صوت فقط · M4A",f.getFormatId(),true,bytesFor(f,duration),true));break;}}}
   if(choices.isEmpty())throw new IOException("لم يتم العثور على صيغة فيديو قابلة للتنزيل");
   result=new Result(info.getTitle()==null?"فيديو":info.getTitle(),url,platform(url),info.getThumbnail(),choices);status="تم التحليل · اختر الجودة";progress=-1;
  }catch(Exception e){status=cancelled?"تم الإلغاء":recordError(e,"تحليل الرابط",session!=null);}finally{YoutubeSession.closeRequest(session);busy=false;revision++;}});
  return true;
 }
 synchronized boolean download(Context context,Result r,Choice choice){
  if(busy||r==null||choice==null)return false;Pending existing=pending(context);
  if(existing!=null){status="يوجد تنزيل غير مكتمل. استأنفه أو احذفه أولًا.";revision++;return false;}
  Pending p=new Pending(UUID.randomUUID().toString(),r.title,r.url,r.thumbnail,choice,0);
  retryCount=0;if(!persist(context,p,0)){status="تعذر حفظ مهمة التنزيل";revision++;return false;}
  return runJob(context,p,false);
 }
 private boolean runJob(Context context,Pending job,boolean resume){
  Context c=context.getApplicationContext();if(!online(c)){scheduleRetry();status="بانتظار الإنترنت · سيستأنف تلقائيًا";revision++;return false;}
  autoRetry=false;busy=true;downloading=true;cancelled=false;diagnostic="";speed="";ageRestricted=false;lastLink=job.url;progress=resume?job.percent:0;status=resume?"جاري استئناف التنزيل…":"جاري تجهيز التنزيل…";processId="nexora-"+UUID.randomUUID();final String pid=processId;revision++;
  worker.execute(()->{File dir=jobDir(c,job);boolean completed=false;File session=null,infoFile=null;final long[] savedAt={0};try{
   init(c);if(cancelled)return;if(!dir.mkdirs()&&!dir.isDirectory())throw new IOException("تعذر إنشاء مجلد التنزيل");
   session=YoutubeSession.openForRequest(c,job.url);
   YoutubeDLRequest q=request(job.url,session);
   if(!resume&&session==null&&cachedUrl.equals(job.url)&&android.os.SystemClock.elapsedRealtime()-cachedAt<CACHE_MS&&!cachedJson.isEmpty()){
    infoFile=File.createTempFile("video-info-",".json",c.getCacheDir());
    try(FileOutputStream out=new FileOutputStream(infoFile)){out.write(cachedJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    q.addOption("--load-info-json",infoFile.getAbsolutePath());invalidateCache();
   }
   q.addOption("-f",job.choice.selector).addOption("-o",new File(dir,"media.%(ext)s").getAbsolutePath()).addOption("--no-mtime").addOption("--newline").addOption("--continue").addOption("--part").addOption("--abort-on-unavailable-fragments").addOption("--fragment-retries","2").addOption("--retry-sleep","1").addOption("--retry-sleep","fragment:1").addOption("--buffer-size","256K");
   int connections=fragments(c);
   boolean aria=selectAria(dir,resume,connections);
   int fragmentCount=connections;
   q.addOption("--concurrent-fragments",Integer.toString(fragmentCount));
   if(aria){
    q.addOption("--downloader","libaria2c.so").addOption("--downloader","dash,m3u8:native");
    q.addOption("--downloader-args","aria2c:-x "+connections+" -s "+connections+" -j 1 --min-split-size=1M --max-tries=2 --retry-wait=1 --connect-timeout=10 --timeout=12 --auto-save-interval=2 --file-allocation=none --stop-with-process="+android.os.Process.myPid());
   }
   status=aria?"محرك Turbo · بدء الاتصال بالخادم":"محرك yt-dlp · بدء الاتصال بالخادم";
   if(job.choice.audio)q.addOption("-x").addOption("--audio-format","m4a");else q.addOption("--merge-output-format","mp4/mkv");
   YoutubeDL.getInstance().execute(q,pid,(Float percent,Long eta,String line)->{
    if(cancelled)return Unit.INSTANCE;
    if(percent!=null&&percent>=0)progress=Math.max(0,Math.min(99,percent.intValue()));
    long seconds=eta==null?-1:eta;
    if(line!=null){
     java.util.regex.Matcher m=NATIVE_SPEED.matcher(line),am=ARIA_SPEED.matcher(line);
     if(m.find())speed=m.group(1);else if(am.find()){speed=am.group(1)+"/s";seconds=ariaEta(line,seconds);}
    }
    boolean merging=line!=null&&(line.contains("[Merger]")||line.contains("[ExtractAudio]"));
    if(!online(c)){status="انقطع الإنترنت · حفظ التحميل";speed="";}else if(merging||line!=null&&(NATIVE_SPEED.matcher(line).find()||ARIA_SPEED.matcher(line).find()||line.startsWith("[download]")))status=merging?"جاري معالجة الصوت والفيديو":("جاري التنزيل · "+Math.max(0,progress)+"%"+(seconds>=0?" · "+seconds+" ث":""));
    long now=android.os.SystemClock.elapsedRealtime();if(now-savedAt[0]>2500){persist(c,job,progress);savedAt[0]=now;}
    return Unit.INSTANCE;
   });
   if(cancelled)return;File[] outputs=dir.listFiles(f->f.isFile()&&f.getName().matches("media\\.(mp4|mkv|webm|mov|m4a|mp3|aac|opus|ogg|flac|wav|3gp)"));
   if(outputs==null||outputs.length!=1||outputs[0].length()==0)throw new IOException("لم يتم العثور على ملف مكتمل");
   status="جاري الحفظ في الهاتف…";File output=outputs[0];String ext=output.getName().substring(output.getName().lastIndexOf('.')+1);String name=filename(job.title,ext);String mime=mime(ext);
   Uri uri=save(c,output,name,mime);remember(c,job.title,job.choice.label,uri.toString(),mime,output.length());completed=true;progress=100;status="اكتمل التنزيل · "+name;
  }catch(Exception ex){if(!cancelled){status=recordError(ex,"تنزيل الملف",session!=null)+" · تم الاحتفاظ بما أمكن من الأجزاء.";if(!online(c)||transientNetwork(ex)){scheduleRetry();status=online(c)?"تعثر الاتصال · إعادة المحاولة تلقائيًا":"بانتظار الإنترنت · سيستأنف تلقائيًا";}}}
  finally{if(infoFile!=null)infoFile.delete();YoutubeSession.closeRequest(session);if(completed){autoRetry=false;retryCount=0;jobs(c).edit().remove("job").commit();deleteTree(dir);}else{persist(c,job,progress);if(cancelled){autoRetry=false;status="تم إيقاف التنزيل مؤقتًا. اضغط استئناف.";} }processId="";speed="";downloading=false;busy=false;revision++;}});
  return true;
 }
 void cancel(){autoRetry=false;if(!busy||!downloading){status="تم إيقاف التنزيل مؤقتًا";revision++;return;}cancelled=true;status="جاري الإيقاف المؤقت…";String id=processId;if(!id.isEmpty())new Thread(()->{try{YoutubeDL.getInstance().destroyProcessById(id);}catch(Exception ignored){}}).start();}
 static String filename(String title,String ext){String safe=title.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim();if(safe.isEmpty())safe="Nexora";if(safe.length()>85)safe=safe.substring(0,85);return safe+"-"+System.currentTimeMillis()+"."+ext;}
 static String mime(String ext){switch(ext){case "m4a":return "audio/mp4";case "mp3":return "audio/mpeg";case "aac":return "audio/aac";case "opus":case "ogg":return "audio/ogg";case "flac":return "audio/flac";case "wav":return "audio/wav";case "mkv":return "video/x-matroska";case "webm":return "video/webm";case "mov":return "video/quicktime";case "3gp":return "video/3gpp";default:return "video/mp4";}}
 static Uri save(Context c,File f,String name,String mime)throws IOException{
  if(Build.VERSION.SDK_INT>=29){ContentResolver resolver=c.getContentResolver();ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);values.put(MediaStore.MediaColumns.MIME_TYPE,mime);values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/Nexora");values.put(MediaStore.MediaColumns.IS_PENDING,1);
   Uri out=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(out==null)throw new IOException("تعذر إنشاء الملف");
   try{try(OutputStream os=resolver.openOutputStream(out)){if(os==null)throw new IOException("تعذر فتح الملف");copy(f,os);}ContentValues ready=new ContentValues();ready.put(MediaStore.MediaColumns.IS_PENDING,0);resolver.update(out,ready,null,null);return out;}catch(Exception e){resolver.delete(out,null,null);throw new IOException("تعذر حفظ الملف",e);}
  }
  File base=c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);File dir=base!=null?new File(base,"Nexora"):new File(c.getFilesDir(),"media");if(!dir.mkdirs()&&!dir.isDirectory())throw new IOException("تعذر إنشاء المجلد");File dest=new File(dir,name);try(FileOutputStream os=new FileOutputStream(dest)){copy(f,os);}return FileProvider.getUriForFile(c,"com.nexora.widgets.media",dest);
 }
 static void copy(File f,OutputStream out)throws IOException{try(InputStream in=new FileInputStream(f)){byte[] b=new byte[1048576];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
 String recordError(Exception e,String stage,boolean authenticated){
  String msg=e.getMessage();if(msg==null||msg.trim().isEmpty())msg=e.getClass().getSimpleName();
  String clean=msg.replaceAll("(?i)https?://[^\\s<>\"']+","[URL]").replaceAll("(?i)(cookie|authorization|token|password)\\s*[:=]\\s*[^\\r\\n]+","$1=[hidden]");
  StringBuilder relevant=new StringBuilder();for(String line:clean.split("\\r?\\n"))if(line.toLowerCase(Locale.US).contains("error")||line.toLowerCase(Locale.US).contains("warning"))relevant.append(line.trim()).append('\n');
  String info=relevant.length()>0?relevant.toString():clean;
  if(info.length()>2400)info=info.substring(info.length()-2400);
  diagnostic=stage+" · Nexora "+BuildConfig.VERSION_NAME+" · yt-dlp "+ENGINE_VERSION+"\n"+(authenticated?"جلسة YouTube مستخدمة. تم إخفاء سجل المحرك لحماية الحساب.":info);
  String s=msg.toLowerCase(Locale.US);
  if(s.contains("sign in to confirm your age")||s.contains("age-restricted")||s.contains("age restricted")){ageRestricted=true;return authenticated?"YouTube لم يمنح الجلسة صلاحية هذا الفيديو. تحقق من الحساب في YouTube.":"هذا الفيديو يتطلب حساب YouTube مخوّلًا. يمكنك استيراد جلسة حسابك من الإعدادات.";} 
  if(s.contains("drm"))return "الفيديو محمي بـ DRM ولا يمكن تنزيله عبر التطبيق.";
  if(s.contains("private video")||s.contains("login")||s.contains("sign in")||s.contains("sign-in")||s.contains("authentication"))return "المنصة تطلب تسجيل الدخول أو إذنًا للوصول. استخدم طريقة التنزيل الرسمية.";
  if(s.contains("403")||s.contains("forbidden"))return "الخادم رفض طلب تنزيل الملف (HTTP 403). افتح تفاصيل الخطأ لمعرفة السبب.";
  if(s.contains("429")||s.contains("too many requests"))return "الخادم يحد من الطلبات مؤقتًا (429). حاول لاحقًا.";
  if(s.contains("requested format")||s.contains("no video formats")||s.contains("format is not available"))return "الصيغة المختارة لم تعد متاحة. أعد تحليل الرابط واختر جودة متوفرة.";
  if(s.contains("no address associated with hostname")||s.contains("temporary failure in name resolution")||s.contains("name or service not known")||s.contains("timed out")||s.contains("timeout")||s.contains("network is unreachable")||s.contains("connection reset"))return "انقطع الاتصال أو تعذر الوصول إلى DNS. أعد الاتصال ثم اضغط استئناف.";
  if(s.contains("no space left")||s.contains("enospc"))return "مساحة التخزين غير كافية.";
  if(s.contains("ffmpeg")||s.contains("ffprobe"))return "مشكلة في معالجة الصوت والفيديو. افتح تفاصيل الخطأ.";
  if(s.contains("404")||s.contains("not available"))return "الملف أو الفيديو غير متاح حاليًا. افتح تفاصيل الخطأ.";
  return "تعذر "+stage+". افتح تفاصيل الخطأ لمعرفة السبب.";
 }
 static JSONArray history(Context c){try{return new JSONArray(c.getSharedPreferences("downloads",0).getString("history","[]"));}catch(Exception e){return new JSONArray();}}
 static synchronized void remember(Context c,String t,String q,String uri,String mime,long size){JSONArray old=history(c),all=new JSONArray();try{JSONObject x=new JSONObject();x.put("title",t);x.put("quality",q);x.put("uri",uri);x.put("mime",mime);x.put("size",size);all.put(x);for(int i=0;i<Math.min(old.length(),199);i++)all.put(old.get(i));c.getSharedPreferences("downloads",0).edit().putString("history",all.toString()).apply();}catch(Exception ignored){}}
}
