package com.nexora.widgets;
import android.content.Context;
import android.net.Uri;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class YoutubeSession {
 private static final String ALIAS="nexora.youtube.session.v1";
 private static final int MAX=1024*1024;
 private static File dir(Context c){return new File(c.getNoBackupFilesDir(),"youtube-session");}
 private static File encrypted(Context c){return new File(dir(c),"session.enc");}
 static synchronized boolean available(Context c){return encrypted(c).isFile();}
 private static void mkdir(Context c)throws IOException{File d=dir(c);if(!d.isDirectory()&&!d.mkdirs())throw new IOException("session directory unavailable");}
 private static SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);java.security.Key k=ks.getKey(ALIAS,null);
  if(k instanceof SecretKey)return (SecretKey)k;
  if(!create)throw new IOException("session key unavailable");
  KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  kg.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());return kg.generateKey();
 }
 private static byte[] read(InputStream in,int limit)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException("file too large");out.write(b,0,n);}return out.toByteArray();}
 static synchronized int importFile(Context c,Uri uri)throws Exception{
  if(uri==null||!"content".equals(uri.getScheme()))throw new IOException("Choose a local document");
  byte[] input;try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot open document");input=read(in,MAX);}
  String source=new String(input,StandardCharsets.UTF_8);java.util.Arrays.fill(input,(byte)0);
  StringBuilder out=new StringBuilder("# Netscape HTTP Cookie File\n");
  int count=0;long now=System.currentTimeMillis()/1000L;
  for(String raw:source.split("\\r?\\n")){
   String line=raw.trim();if(line.isEmpty()||(line.startsWith("#")&&!line.startsWith("#HttpOnly_")))continue;
   String[] f=raw.split("\\t",-1);if(f.length!=7)continue;
   String domain=f[0].replaceFirst("^#HttpOnly_","").replaceFirst("^\\.","").toLowerCase(Locale.US);
   if(!DownloadEngine.site(domain,"youtube.com"))continue;
   if(!("TRUE".equals(f[1])||"FALSE".equals(f[1]))||!("TRUE".equals(f[3])||"FALSE".equals(f[3]))||!f[2].startsWith("/")||f[5].isEmpty())continue;
   long expiry;try{expiry=Long.parseLong(f[4]);}catch(NumberFormatException ex){continue;}
   if(expiry<0||(expiry>0&&expiry<=now))continue;
   boolean control=false;for(String x:f)for(int i=0;i<x.length();i++)if(Character.isISOControl(x.charAt(i)))control=true;
   if(control)continue;
   out.append(raw).append('\n');count++;
  }
  if(count==0)throw new IOException("No valid YouTube cookies");
  mkdir(c);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true));byte[] iv=cipher.getIV();byte[] plain=out.toString().getBytes(StandardCharsets.UTF_8);byte[] sealed;
  try{sealed=cipher.doFinal(plain);}finally{java.util.Arrays.fill(plain,(byte)0);}
  File tmp=File.createTempFile("import-",".enc",dir(c));try{try(FileOutputStream stream=new FileOutputStream(tmp)){stream.write(iv.length);stream.write(iv);stream.write(sealed);stream.getFD().sync();}java.nio.file.Files.move(tmp.toPath(),encrypted(c).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}finally{tmp.delete();}
  return count;
 }
 static synchronized File openForRequest(Context c,String url)throws Exception{
  if(!"YouTube".equals(DownloadEngine.platform(url))||!available(c))return null;
  byte[] data;try(InputStream in=new FileInputStream(encrypted(c))){data=read(in,MAX+128);}
  if(data.length<30||data[0]!=12)throw new IOException("Invalid session");
  byte[] iv=java.util.Arrays.copyOfRange(data,1,13);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,iv));
  byte[] plain=cipher.doFinal(data,13,data.length-13);File temp=File.createTempFile("request-",".txt",dir(c));boolean ok=false;
  try{try(FileOutputStream stream=new FileOutputStream(temp)){stream.write(plain);}ok=true;return temp;}finally{java.util.Arrays.fill(plain,(byte)0);if(!ok)temp.delete();}
 }
 static void closeRequest(File f){if(f!=null)f.delete();}
 static synchronized void cleanup(Context c){File[] files=dir(c).listFiles();if(files!=null)for(File f:files)if(f.getName().startsWith("request-")||f.getName().startsWith("import-"))f.delete();}
 static synchronized void clear(Context c)throws Exception{
  if(encrypted(c).exists()&&!encrypted(c).delete())throw new IOException("Cannot delete session");
  cleanup(c);KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias(ALIAS))ks.deleteEntry(ALIAS);
 }
}
