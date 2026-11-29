package studio.stillwater.app;

import android.graphics.*;
import android.os.PowerManager;
import android.os.Build;
import android.os.SystemClock;

/** Shared, allocation-free steady-state mesh renderer. Time advances only between visible frames. */
final class Picture {
    final Scene scene;
    private final float[] vertices=new float[Field.COUNT*2];
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private double seconds;
    private long last;
    Picture(Scene scene) { this.scene=scene; }
    void resume() { last=0; }
    int delay(PowerManager power) {
        if (power.isPowerSaveMode() || (Build.VERSION.SDK_INT>=29 &&
                power.getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_MODERATE)) return 100;
        return scene.get("quality",1)==0 ? 66 : 33;
    }
    void draw(Canvas c, boolean compare) {
        int w=c.getWidth(),h=c.getHeight();
        if(w<=0 || h<=0) return;
        long now=SystemClock.elapsedRealtimeNanos();
        if(last!=0) seconds+=Math.min(.12,(now-last)*1e-9)*(.25+scene.get("speed",42)*.018);
        last=now;
        float scale=Math.max(w/(float)scene.original.getWidth(), h/(float)scene.original.getHeight());
        float sw=scene.original.getWidth()*scale, sh=scene.original.getHeight()*scale;
        float left=Math.max(w-sw,Math.min(0,w*.5f-sw*scene.get("frameX",Math.round(scene.focusX*100))/100f));
        float top=Math.max(h-sh,Math.min(0,h*.5f-sh*scene.get("frameY",Math.round(scene.focusY*100))/100f));
        float amplitude=Math.min(Math.min(sw,sh)/Field.N*.21f,Math.min(w,h)*.006f)*scene.get("motion",55)/100f;
        int effects=scene.get("effects",15);
        for(int i=0;i<Field.COUNT;i++) {
            int k=scene.materials[i];
            float x=(i%(Field.N+1))/(float)Field.N, y=(i/(Field.N+1))/(float)Field.N;
            float displacement=compare || (effects&k)==0 ? 0 : (float)Field.wave(k,seconds,x,y)*amplitude*scene.weights[i];
            vertices[i*2]=left+sw*x+displacement;
            vertices[i*2+1]=top+sh*y+displacement*(k==Field.WATER?.43f:.17f);
        }
        int blend=compare?0:Math.round(scene.get("enhance",65)*2.55f);
        paint.setColor(Color.WHITE);
        if(blend<255) c.drawBitmapMesh(scene.original,Field.N,Field.N,vertices,0,null,0,paint);
        if(blend>0) {
            paint.setAlpha(blend);
            c.drawBitmapMesh(scene.enhanced,Field.N,Field.N,vertices,0,null,0,paint);
        }
        if(!compare && (effects&8)!=0) {
            int alpha=(int)((4+2*Math.sin(seconds*.31)+2*Math.sin(seconds*.19))*scene.get("motion",55)/100);
            c.drawColor(Color.argb(alpha,255,226,175));
        }
    }
}
