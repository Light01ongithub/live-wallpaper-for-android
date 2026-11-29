package studio.stillwater.app;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.io.IOException;
import java.util.concurrent.*;

public final class LivingWallpaper extends WallpaperService {
    @Override public Engine onCreateEngine() { return new LivingEngine(); }

    private final class LivingEngine extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        final Handler ui=new Handler(Looper.getMainLooper());
        final ExecutorService loader=Executors.newSingleThreadExecutor();
        final SharedPreferences library=getSharedPreferences("library",0);
        Picture picture;
        boolean visible, surface, closed;
        String requested;
        int generation;
        final Runnable frame=this::render;
        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            library.registerOnSharedPreferenceChangeListener(this);
            load();
        }
        @Override public void onSharedPreferenceChanged(SharedPreferences p,String key) { load(); }
        private void load() {
            String id=library.getString(isPreview()?"candidate":"active",null);
            if(id==null) id=library.getString("active",null);
            if(id==null) { String[] ids=Scene.list(LivingWallpaper.this); if(ids.length>0) id=ids[0]; }
            if(id==null || id.equals(requested) || closed) return;
            requested=id;
            final String selected=id; final int ticket=++generation;
            loader.execute(()->{
                try {
                    Picture next=new Picture(new Scene(LivingWallpaper.this,selected));
                    ui.post(()->{ if(!closed && ticket==generation) { picture=next; render(); } });
                } catch(IOException e) { ui.post(()->{ if(ticket==generation) requested=null; }); }
            });
        }
        @Override public void onVisibilityChanged(boolean value) {
            visible=value; if(picture!=null) picture.resume();
            if(value) load();
            render();
        }
        @Override public void onSurfaceChanged(SurfaceHolder holder,int fmt,int w,int h) {
            super.onSurfaceChanged(holder,fmt,w,h); surface=true; render();
        }
        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder) { render(); }
        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            surface=false; ui.removeCallbacks(frame); super.onSurfaceDestroyed(holder);
        }
        private void render() {
            ui.removeCallbacks(frame);
            if(!surface || closed || !visible) return;
            PowerManager power=getSystemService(PowerManager.class);
            if(!power.isInteractive()) { ui.postDelayed(frame,1000); return; }
            SurfaceHolder holder=getSurfaceHolder();
            try {
                Canvas c=holder.lockHardwareCanvas();
                try {
                    if(picture==null) c.drawColor(0xff193a34);
                    else picture.draw(c,false);
                } finally { holder.unlockCanvasAndPost(c); }
            } catch(IllegalStateException | android.view.Surface.OutOfResourcesException ignored) {
                // Surface replacement races a frame during rotation or picker transitions.
            }
            if(picture!=null) ui.postDelayed(frame,picture.delay(power));
        }
        @Override public void onDestroy() {
            closed=true; ui.removeCallbacks(frame); library.unregisterOnSharedPreferenceChangeListener(this);
            loader.shutdownNow(); picture=null; super.onDestroy();
        }
    }
}
