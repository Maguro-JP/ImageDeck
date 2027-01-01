package jp.imagedeck.app;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import org.json.*;

public class Main extends Activity {
    WebView web;
    Store store;
    ShortcutManager shortcuts;
    final Set<String> targets=new HashSet<>();
    public void onCreate(Bundle b){
        super.onCreate(b);
        store=new Store(this);
        shortcuts=getSystemService(ShortcutManager.class);
        web=new WebView(this);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
        });
        web.addJavascriptInterface(new Bridge(),"Android");
        web.loadUrl("file:///android_asset/index.html");
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
        web.evaluateJavascript("route("+JSONObject.quote(intent.getStringExtra("deck"))+")",null);
    }
    public void onBackPressed(){web.evaluateJavascript("back()",null);}
    public class Bridge {
        @JavascriptInterface public void finishScreen(){runOnUiThread(()->finish());}
        @JavascriptInterface public String initial(){return getIntent().getStringExtra("deck");}
        @JavascriptInterface public String load(){return store.read();}
        @JavascriptInterface public boolean save(String data){
            if(!store.write(data))return false;
            try{
                for(ShortcutInfo s:shortcuts.getPinnedShortcuts()){
                    JSONObject deck=store.find(s.getId());
                    if(deck==null)shortcuts.disableShortcuts(Collections.singletonList(s.getId()),"削除されたデッキです");
                    else shortcuts.updateShortcuts(Collections.singletonList(store.shortcut(deck)));
                }
            }catch(Exception e){android.util.Log.w("ImageDeck","Shortcut refresh failed",e);}
            Widget.refresh(Main.this);
            return true;
        }
        @JavascriptInterface public String apps(){
            JSONArray result=new JSONArray();
            PackageManager pm=getPackageManager();
            List<ResolveInfo> list=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
            list.sort(new ResolveInfo.DisplayNameComparator(pm));
            for(ResolveInfo r:list){
                ActivityInfo a=r.activityInfo;
                if(!a.exported||a.packageName.equals(getPackageName()))continue;
                String id=new ComponentName(a.packageName,a.name).flattenToString();
                try{
                    result.put(new JSONObject().put("name",r.loadLabel(pm).toString()).put("id",id)
                        .put("icon",Store.encode(Store.bitmap(r.loadIcon(pm),96),true)));
                    targets.add(id);
                }catch(Exception ignored){}
            }
            return result.toString();
        }
        @JavascriptInterface public boolean launch(String id){
            if(!targets.contains(id))return false;
            try{startActivity(Store.launch(id));return true;}catch(Exception e){return false;}
        }
        @JavascriptInterface public boolean pin(String id){
            try{return shortcuts.isRequestPinShortcutSupported()&&shortcuts.requestPinShortcut(store.shortcut(store.find(id)),null);}
            catch(Exception e){return false;}
        }
        @JavascriptInterface public void documents(boolean export){
            Intent i=new Intent(export?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
            if(export)i.putExtra(Intent.EXTRA_TITLE,"ImageDeck.json");
            runOnUiThread(()->startActivityForResult(i,export?11:12));
        }
        @JavascriptInterface public void photo(){
            runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),10));
        }
    }
    protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(result!=RESULT_OK||intent==null)return;
        new Thread(()->{
            try{
                if(request==11){
                    try(OutputStream out=getContentResolver().openOutputStream(intent.getData(),"wt")){
                        out.write(store.read().getBytes("UTF-8"));
                    }
                    runOnUiThread(()->Toast.makeText(this,"保存しました",Toast.LENGTH_SHORT).show());
                    return;
                }
                if(request==12){
                    try(InputStream in=getContentResolver().openInputStream(intent.getData())){
                        ByteArrayOutputStream out=new ByteArrayOutputStream();
                        byte[] chunk=new byte[8192];
                        int n;
                        while((n=in.read(chunk))!=-1){
                            if(out.size()+n>16777216)throw new IOException();
                            out.write(chunk,0,n);
                        }
                        String raw=JSONObject.quote(out.toString("UTF-8"));
                        runOnUiThread(()->web.evaluateJavascript("importData("+raw+")",null));
                    }
                    return;
                }
                BitmapFactory.Options opts=new BitmapFactory.Options();
                opts.inJustDecodeBounds=true;
                try(InputStream in=getContentResolver().openInputStream(intent.getData())){BitmapFactory.decodeStream(in,null,opts);}
                opts.inJustDecodeBounds=false;
                opts.inSampleSize=1;
                while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>1280)opts.inSampleSize*=2;
                try(InputStream in=getContentResolver().openInputStream(intent.getData())){
                    Bitmap b=BitmapFactory.decodeStream(in,null,opts);
                    String value=Store.encode(b,b.hasAlpha());
                    runOnUiThread(()->web.evaluateJavascript("received('"+value+"')",null));
                }
            }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"ファイルを処理できませんでした",Toast.LENGTH_SHORT).show());}
        }).start();
    }
}
