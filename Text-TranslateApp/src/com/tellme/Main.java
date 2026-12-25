package com.tellme.app;
import android.app.*; import android.os.*; import android.view.*; import android.widget.*;
import android.speech.tts.TextToSpeech; import android.content.Intent;
import java.io.*; import java.net.*; import java.util.*; import org.json.JSONObject;

public class Main extends Activity {
 static final String[] NAMES={"Kannada","Telugu","Tamil","Malayalam"}, CODES={"kn","te","ta","ml"};
 EditText input; Spinner lang; TextView count,status,output; Button speak; TextToSpeech tts; boolean ready,dead;

 protected void onCreate(Bundle b){
  super.onCreate(b);
  LinearLayout l=new LinearLayout(this); l.setOrientation(1); int p=(int)(20*getResources().getDisplayMetrics().density); l.setPadding(p,p,p,p);
  TextView title=text(l,"Tell Me",30);
  input=new EditText(this); input.setId(1); input.setHint("Type in English (up to 250 words)"); input.setMinLines(6); input.setGravity(Gravity.TOP); l.addView(input);
  count=text(l,"0 / 250 words",13);
  lang=new Spinner(this); lang.setId(2); lang.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,NAMES)); l.addView(lang);
  speak=new Button(this); speak.setText("Speak"); l.addView(speak);
  status=text(l,"",14); output=text(l,"",18); output.setTextIsSelectable(true);
  Button info=new Button(this); info.setText("App info"); l.addView(info);
  info.setOnClickListener(new View.OnClickListener(){public void onClick(View v){alert("Created by: Ravishankar\n\nDescription: Tell Me translates English text (up to 250 words) into Kannada, Telugu, Tamil or Malayalam and reads it aloud. Translation needs an internet connection, and your text is sent to the MyMemory translation service.\n\nWorks on: Android 6.0 (API 23) and above\n\nVersion 0.02");}});
  text(l,"Version 0.02",12);
  ScrollView s=new ScrollView(this); s.addView(l); setContentView(s);
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence c,int a,int d,int e){}
   public void onTextChanged(CharSequence c,int a,int d,int e){}
   public void afterTextChanged(android.text.Editable e){count.setText(words(e.toString())+" / 250 words");}
  });
  speak.setOnClickListener(new View.OnClickListener(){public void onClick(View v){go();}});
  tts=new TextToSpeech(this,new TextToSpeech.OnInitListener(){public void onInit(int r){ready=r==TextToSpeech.SUCCESS;}});
 }
 TextView text(LinearLayout l,String s,int size){TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setPadding(0,8,0,8); l.addView(t); return t;}
 static int words(String s){s=s.trim(); return s.isEmpty()?0:s.split("\\s+").length;}
 void alert(String m){new AlertDialog.Builder(this).setTitle("Tell Me").setMessage(m).setPositiveButton("OK",null).show();}

 void go(){
  final String src=input.getText().toString().trim(); final int i=lang.getSelectedItemPosition();
  if(src.isEmpty()){alert("Please type some English text first.");return;}
  if(words(src)>250){alert("Please shorten the text to 250 words or fewer.");return;}
  tts.stop(); speak.setEnabled(false); status.setText("Translating to "+NAMES[i]+"..."); output.setText("");
  new Thread(new Runnable(){public void run(){
   String r=null,err=null;
   try{r=translate(src,CODES[i]);}catch(Exception e){err=e.getMessage();}
   final String out=r,fail=err;
   runOnUiThread(new Runnable(){public void run(){
    if(dead)return;
    speak.setEnabled(true); status.setText("");
    if(out==null){alert("Translation failed. Check your internet connection and try again.\n\n"+fail);return;}
    output.setText(out); say(out,i);
   }});
  }}).start();
 }
 void say(String s,int i){
  if(!ready){alert("Text-to-speech is not available. Enable or install Speech Services by Google.");return;}
  if(tts.setLanguage(new Locale(CODES[i],"IN"))<0){
   new AlertDialog.Builder(this).setTitle("Voice missing").setMessage("Install the "+NAMES[i]+" voice, then press Speak again.")
    .setPositiveButton("Open settings",new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int w){
     try{startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));}catch(Exception e){alert("Open Settings and search for Text-to-speech.");}
    }}).setNegativeButton("Cancel",null).show(); return;}
  tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"tellme");
 }
 // MyMemory accepts at most 500 bytes per request, so send small pieces.
 static String translate(String s,String code)throws Exception{
  StringBuilder all=new StringBuilder(),part=new StringBuilder();
  for(String w:s.split("\\s+")){
   if(part.length()>0&&(part+" "+w).getBytes("UTF-8").length>450){all.append(call(part.toString(),code)).append(' ');part.setLength(0);}
   if(part.length()>0)part.append(' ');
   part.append(w);
   if(w.matches(".*[.!?]$")&&part.length()>200){all.append(call(part.toString(),code)).append(' ');part.setLength(0);}
  }
  if(part.length()>0)all.append(call(part.toString(),code));
  return all.toString().trim();
 }
 static String call(String q,String code)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL("https://api.mymemory.translated.net/get?langpair=en%7C"+code+"&q="+URLEncoder.encode(q,"UTF-8")).openConnection();
  c.setConnectTimeout(15000); c.setReadTimeout(20000);
  try{
   BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
   StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line);
   JSONObject j=new JSONObject(b.toString());
   if(j.optInt("responseStatus")!=200)throw new IOException(j.optString("responseDetails","Service error"));
   return android.text.Html.fromHtml(j.getJSONObject("responseData").getString("translatedText")).toString();
  }finally{c.disconnect();}
 }
 protected void onDestroy(){dead=true; tts.shutdown(); super.onDestroy();}
}
