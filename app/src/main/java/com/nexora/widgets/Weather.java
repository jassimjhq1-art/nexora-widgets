package com.nexora.widgets;
import android.content.*; import org.json.*; import java.net.*; import java.io.*;
final class Weather {
 static void refresh(Context c) throws Exception {
  android.content.SharedPreferences p=Store.p(c); double lat=Double.parseDouble(p.getString("lat","26.2235")), lon=Double.parseDouble(p.getString("lon","50.5876"));
  if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)throw new IOException("Invalid coordinates");
  URL url=new URL("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,weather_code&timezone=auto");
  HttpURLConnection h=(HttpURLConnection)url.openConnection();h.setConnectTimeout(3500);h.setReadTimeout(3500);
  try(InputStream in=h.getInputStream()){JSONObject j=new JSONObject(new String(Updates.read(in,500000),java.nio.charset.StandardCharsets.UTF_8)).getJSONObject("current");int code=j.getInt("weather_code");String desc=code==0?"صحو":code<=3?"غائم جزئيًا":code<=48?"ضباب":code>=95?"عواصف":code>=71&&code<=77?"ثلوج":"هطول";p.edit().putString("weather",Math.round(j.getDouble("temperature_2m"))+"°").putString("weatherDetail",desc+" · "+p.getString("city","المنامة")).putLong("weatherAt",System.currentTimeMillis()).apply();}finally{h.disconnect();}
 }
}