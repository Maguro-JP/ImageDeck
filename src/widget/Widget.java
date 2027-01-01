package jp.imagedeck.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;

public class Widget extends AppWidgetProvider {
    static class WidgetConfig {
        final int id,limit;
        final String deckId,size,layout;
        WidgetConfig(Context c,int widgetId){
            id=widgetId;
            deckId=c.getSharedPreferences("widgets",0).getString(""+id,"");
            Bundle options=AppWidgetManager.getInstance(c).getAppWidgetOptions(id);
            int width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
            int height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            if(width<105){size="1x1";limit=0;}
            else if(height<100){size="2x1";limit=1;}
            else if(width<230){size="2x2";limit=2;}
            else{size="4x2";limit=3;}
            layout=limit==0?"cover_only":limit==1?"quick_launch":"mini_list";
        }
    }
    static PendingIntent tap(Context c,int id,Intent intent){
        return PendingIntent.getActivity(c,id,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void draw(Context c,int id){
        Store store=new Store(c);
        WidgetConfig cfg=new WidgetConfig(c,id);
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.widget);
        views.removeAllViews(R.id.apps);
        int count=0;
        try{
            JSONObject deck=store.find(cfg.deckId);
            if(deck==null)throw new JSONException("missing");
            views.setImageViewBitmap(R.id.cover,android.media.ThumbnailUtils.extractThumbnail(store.cover(deck),240,240));
            views.setContentDescription(R.id.cover,deck.getString("title"));
            views.setOnClickPendingIntent(R.id.cover,tap(c,id,store.open(cfg.deckId)));
            JSONArray entries=new JSONObject(store.read()).getJSONArray("entries");
            for(int j=0;j<entries.length()&&count<cfg.limit;j++){
                JSONObject e=entries.getJSONObject(j);
                if(!cfg.deckId.equals(e.getString("deckId")))continue;
                Intent intent=Store.launch(e.getString("target"));
                boolean visible=false;
                for(android.content.pm.ResolveInfo r:c.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(intent.getComponent().getPackageName()),0))
                    if(r.activityInfo.exported&&r.activityInfo.name.equals(intent.getComponent().getClassName()))visible=true;
                if(!visible)continue;
                RemoteViews row=new RemoteViews(c.getPackageName(),R.layout.app);
                row.setTextViewText(R.id.entry,e.getString("name"));
                row.setOnClickPendingIntent(R.id.entry,tap(c,id,intent));
                views.addView(R.id.apps,row);
                count++;
            }
        }catch(Exception e){
            views.setImageViewResource(R.id.cover,R.drawable.logo);
            views.setOnClickPendingIntent(R.id.cover,tap(c,id,store.open("")));
        }
        views.setViewVisibility(R.id.apps,count>0?View.VISIBLE:View.GONE);
        AppWidgetManager.getInstance(c).updateAppWidget(id,views);
    }
    static void refresh(Context c){
        for(int id:AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,Widget.class)))draw(c,id);
    }
    public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)draw(c,id);}
    public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle b){draw(c,id);}
    public void onDeleted(Context c,int[] ids){
        SharedPreferences.Editor edit=c.getSharedPreferences("widgets",0).edit();
        for(int id:ids)edit.remove(""+id);
        edit.apply();
    }
}
