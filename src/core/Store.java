package jp.imagedeck.app;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

class Store {
    final Context context;
    final AtomicFile file;
    Store(Context c){
        context=c;
        file=new AtomicFile(new File(c.getFilesDir(),"decks.json"));
    }
    String read(){
        try{return new String(file.readFully(),StandardCharsets.UTF_8);}
        catch(IOException e){return "";}
    }
    boolean write(String data){
        FileOutputStream out=null;
        try{
            new JSONObject(data).getJSONArray("decks");
            out=file.startWrite();
            out.write(data.getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
            return true;
        }catch(Exception e){file.failWrite(out);return false;}
    }
    static Bitmap bitmap(Drawable d,int size){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        d.setBounds(0,0,size,size);
        d.draw(new Canvas(b));
        return b;
    }
    static String encode(Bitmap b,boolean png){
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        b.compress(png?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,85,out);
        return "data:image/"+(png?"png":"jpeg")+";base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
    }
    static Intent launch(String id){
        return Intent.makeMainActivity(ComponentName.unflattenFromString(id));
    }
    Intent open(String id){
        return new Intent(context,Main.class).setAction(Intent.ACTION_VIEW).putExtra("deck",id)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }
    Bitmap cover(JSONObject deck){
        try{
            JSONObject c=deck.getJSONObject("cover");
            String v=c.getString("value");
            if(c.getString("type").equals("icon"))
                return bitmap(context.getPackageManager().getActivityIcon(ComponentName.unflattenFromString(v)),192);
            if(v.startsWith("data:")){
                byte[] raw=Base64.decode(v.substring(v.indexOf(',')+1),Base64.DEFAULT);
                return BitmapFactory.decodeByteArray(raw,0,raw.length);
            }
            try(InputStream in=context.getAssets().open(v)){return BitmapFactory.decodeStream(in);}
        }catch(Exception e){return bitmap(context.getDrawable(R.drawable.logo),192);}
    }
    JSONObject find(String id)throws Exception{
        JSONArray decks=new JSONObject(read()).getJSONArray("decks");
        for(int j=0;j<decks.length();j++)
            if(decks.getJSONObject(j).getString("id").equals(id))return decks.getJSONObject(j);
        return null;
    }
    ShortcutInfo shortcut(JSONObject d)throws Exception{
        String id=d.getString("id");
        Bitmap b=android.media.ThumbnailUtils.extractThumbnail(cover(d),192,192);
        return new ShortcutInfo.Builder(context,id).setShortLabel(d.getString("title"))
            .setIcon(Icon.createWithBitmap(b)).setIntent(open(id)).build();
    }
}
