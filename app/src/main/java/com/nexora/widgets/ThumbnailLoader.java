package com.nexora.widgets;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.view.View;
import java.net.*;
import java.io.*;
import java.util.Locale;

final class ThumbnailLoader {
 private static final java.util.concurrent.ExecutorService pool=java.util.concurrent.Executors.newFixedThreadPool(2);
 static boolean allowed(String h){if(h==null)return false;h=h.toLowerCase(Locale.US);return DownloadEngine.site(h,"ytimg.com")||DownloadEngine.site(h,"googleusercontent.com")||DownloadEngine.site(h,"cdninstagram.com")||DownloadEngine.site(h,"fbcdn.net")||DownloadEngine.site(h,"tiktokcdn.com")||DownloadEngine.site(h,"tiktokcdn-us.com")||DownloadEngine.site(h,"tiktokcdn-eu.com")||DownloadEngine.site(h,"byteoversea.com")||DownloadEngine.site(h,"ibytedtos.com")||DownloadEngine.site(h,"tiktokv.com");}
 static void load(Activity a,ImageView view,String url){if(url==null||url.isEmpty()){view.setVisibility(View.GONE);return;}view.setTag(url);pool.execute(()->{Bitmap b=null;try{URL u=new URL(url);if(!"https".equalsIgnoreCase(u.getProtocol())||!allowed(u.getHost()))throw new IOException("Unsupported thumbnail host");HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(7000);try{if(c.getResponseCode()!=200)throw new IOException("Thumbnail unavailable");try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] chunk=new byte[8192];int n;while((n=in.read(chunk))!=-1){if(out.size()+n>5*1024*1024)throw new IOException("Image too large");out.write(chunk,0,n);}byte[] data=out.toByteArray();BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opt);if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException("Invalid image");opt.inSampleSize=1;while(opt.outWidth/opt.inSampleSize>1400||opt.outHeight/opt.inSampleSize>1000)opt.inSampleSize*=2;opt.inJustDecodeBounds=false;b=BitmapFactory.decodeByteArray(data,0,data.length,opt);}}finally{c.disconnect();}}catch(Exception ignored){}final Bitmap image=b;a.runOnUiThread(()->{if(!a.isDestroyed()&&url.equals(view.getTag())){if(image!=null)view.setImageBitmap(image);else view.setVisibility(View.GONE);}});});}
}
