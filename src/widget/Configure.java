package jp.imagedeck.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import org.json.*;

public class Configure extends Activity {
    protected void onCreate(Bundle b){
        super.onCreate(b);
        setResult(RESULT_CANCELED);
        int id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
        AppWidgetProviderInfo info=AppWidgetManager.getInstance(this).getAppWidgetInfo(id);
        if(info==null||!info.provider.equals(new ComponentName(this,Widget.class))){finish();return;}
        try{
            JSONArray decks=new JSONObject(new Store(this).read()).getJSONArray("decks");
            if(decks.length()==0)throw new JSONException("empty");
            String[] titles=new String[decks.length()];
            String[] ids=new String[decks.length()];
            for(int j=0;j<titles.length;j++){
                titles[j]=decks.getJSONObject(j).getString("title");
                ids[j]=decks.getJSONObject(j).getString("id");
            }
            new AlertDialog.Builder(this).setTitle("デッキを選択").setItems(titles,(dialog,j)->{
                getSharedPreferences("widgets",0).edit().putString(""+id,ids[j]).apply();
                Widget.draw(this,id);
                setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));
                finish();
            }).setOnCancelListener(d->finish()).show();
        }catch(Exception e){
            new AlertDialog.Builder(this).setMessage("ImageDeck でデッキを作成してから追加してください。")
                .setPositiveButton("閉じる",null).setOnDismissListener(d->finish()).show();
        }
    }
}
