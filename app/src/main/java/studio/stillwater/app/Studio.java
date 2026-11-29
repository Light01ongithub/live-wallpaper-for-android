package studio.stillwater.app;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

/** Activity owns navigation. Import work retains only application context across rotation. */
public final class Studio extends Activity {
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final int PICK=11, APPLY=12;
    private static final class Task {
        Studio owner;
        String stage="Opening scene…", id, error;
        Scene scene;
        boolean done;
        void progress(String s) { MAIN.post(()->{stage=s; if(owner!=null) owner.status.setText(s);}); }
        void finish() { MAIN.post(()->{done=true; if(owner!=null) owner.complete();}); }
    }
    private Task task;
    private Scene scene;
    private FrameLayout frame;
    private LinearLayout column;
    private TextView status;
    private Preview preview;
    private boolean full, dark, compare;
    private int paper, ink, soft, accent, pale;
    private String pendingUri, applying;

    @Override public void onCreate(Bundle state) {
        dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        if(dark) setTheme(android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        paper=dark?0xff14201e:0xfff6f5ee; ink=dark?0xffeff4df:0xff183d35;
        soft=dark?0xffb5c7bc:0xff4f665e; accent=dark?0xffc3dfb5:0xff214f43; pale=dark?0xff243731:0xffe5ebe0;
        getWindow().setStatusBarColor(paper); getWindow().setNavigationBarColor(paper);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if(state!=null) { full=state.getBoolean("full"); applying=state.getString("applying"); pendingUri=state.getString("uri"); }
        task=(Task)getLastNonConfigurationInstance();
        if(task!=null) { busy(); task.owner=this; if(task.done) complete(); }
        else if(pendingUri!=null) importPhoto(Uri.parse(pendingUri));
        else if(state!=null && state.getString("scene")!=null) open(state.getString("scene"));
        else library();
    }
    @Override public Object onRetainNonConfigurationInstance() { return task; }
    @Override public void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString("scene",scene!=null?scene.id:task==null?null:task.id);
        b.putString("uri",pendingUri); b.putString("applying",applying); b.putBoolean("full",full);
    }
    @Override public void onDestroy() { if(task!=null) task.owner=null; super.onDestroy(); }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String value,int size,int color,boolean display) {
        TextView v=new TextView(this); v.setText(value); v.setTextColor(color); v.setTextSize(size);
        v.setTypeface(Typeface.create(display?"serif":"sans-serif",Typeface.NORMAL)); return v;
    }
    private Button button(String s,boolean primary,Runnable action) {
        Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(15);
        b.setTextColor(primary?paper:ink); b.setBackground(shape(primary?accent:pale,24));
        b.setOnClickListener(v->action.run()); b.setMinHeight(dp(48)); return b;
    }
    private void page(boolean scroll) {
        int bars=dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(full?View.SYSTEM_UI_FLAG_FULLSCREEN|
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY:bars);
        preview=null;
        frame=new FrameLayout(this); frame.setBackgroundColor(paper); setContentView(frame);
        column=new LinearLayout(this); column.setOrientation(LinearLayout.VERTICAL); column.setPadding(dp(22),dp(18),dp(22),dp(22));
        if(scroll) { ScrollView sc=new ScrollView(this); sc.setFillViewport(true); sc.addView(column); frame.addView(sc); }
        else frame.addView(column);
    }
    private void add(View v,int height,int margin) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?height:dp(height)); p.topMargin=dp(margin); column.addView(v,p);
    }
    private void library() {
        full=false; scene=null; compare=false; page(true);
        add(text("Stillwater",42,ink,true),-2,0);
        FrameLayout hero=new FrameLayout(this); hero.setBackground(shape(pale,22)); hero.setClipToOutline(true);
        ImageView cover=new ImageView(this); cover.setScaleType(ImageView.ScaleType.CENTER_CROP); cover.setImageResource(R.drawable.alpine);
        hero.addView(cover,new FrameLayout.LayoutParams(-1,-1));
        TextView label=text("Alpine lake   ↗",23,0xffffffff,true); label.setPadding(dp(16),dp(9),dp(16),dp(12));
        label.setBackground(shape(0xad133c36,16));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START); lp.setMargins(dp(12),0,dp(12),dp(12)); hero.addView(label,lp);
        hero.setContentDescription("Create a scene from the Alpine lake illustration"); hero.setOnClickListener(v->importPhoto(Uri.parse("android.resource://"+getPackageName()+"/"+R.drawable.alpine)));
        add(hero,224,18);
        add(button("Import an image",true,()->{
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try { startActivityForResult(pick,PICK); } catch(ActivityNotFoundException e) { message("No image picker is available."); }
        }),52,14);
        add(text("Your collection",25,ink,true),-2,26);
        String[] ids=Scene.list(this);
        if(ids.length==0) add(text("Import a photo or try Alpine lake to create your first living wallpaper.",16,soft,false),-2,8);
        for(String id:ids) {
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8),dp(8),dp(16),dp(8)); row.setBackground(shape(pale,16));
            ImageView image=new ImageView(this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            BitmapFactory.Options opt=new BitmapFactory.Options(); opt.inSampleSize=2;
            image.setImageBitmap(BitmapFactory.decodeFile(new File(new File(Scene.root(this),id),"thumb.jpg").getPath(),opt));
            row.addView(image,dp(66),dp(60));
            String name=getSharedPreferences("scene-"+id,0).getString("name","Untitled scene");
            TextView title=text(name,18,ink,false); title.setPadding(dp(14),0,0,0); row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(text("›",25,soft,false)); row.setOnClickListener(v->open(id)); add(row,76,8);
        }
    }
    private void busy() {
        page(false); column.setGravity(Gravity.CENTER); ProgressBar p=new ProgressBar(this); column.addView(p,dp(44),dp(44));
        status=text(task.stage,19,ink,true); add(status,-2,18); status.setGravity(Gravity.CENTER);
    }
    private void begin(String id,Uri uri) {
        task=new Task(); Task job=task; job.id=id; job.owner=this; busy();
        Context ctx=getApplicationContext();
        WORK.execute(()->{
            try {
                if(uri!=null) {
                    job.id=Importer.create(ctx,uri,job::progress);
                    if("android.resource".equals(uri.getScheme())) ctx.getSharedPreferences("scene-"+job.id,0).edit().putString("name","Alpine lake").apply();
                }
                job.scene=new Scene(ctx,job.id);
            } catch(Exception | OutOfMemoryError | UnsatisfiedLinkError e) {
                job.error="Couldn’t open this scene. Check available storage and try a smaller JPEG, PNG or WebP image.";
                android.util.Log.w("Stillwater","Scene processing failed",e);
            }
            job.finish();
        });
    }
    private void complete() {
        Task done=task; task=null; done.owner=null; pendingUri=null;
        if(done.error!=null) { library(); message(done.error); }
        else { scene=done.scene; editor(); }
    }
    private void open(String id) { begin(id,null); }
    private void importPhoto(Uri u) { pendingUri=u.toString(); begin(null,u); }
    private void message(String s) { new AlertDialog.Builder(this).setMessage(s).setPositiveButton("OK",null).show(); }
    @Override public void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request==PICK && result==RESULT_OK && data!=null && data.getData()!=null) importPhoto(data.getData());
        if(request==APPLY) {
            SharedPreferences.Editor settings=getSharedPreferences("library",0).edit();
            if(result==RESULT_OK && applying!=null) settings.putString("active",applying);
            settings.remove("candidate").apply(); applying=null;
        }
    }
    private void applyScene() {
        applying=scene.id;
        getSharedPreferences("library",0).edit().putString("candidate",applying).apply();
        Intent intent=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,new ComponentName(this,LivingWallpaper.class));
        try { startActivityForResult(intent,APPLY); }
        catch(ActivityNotFoundException e) {
            getSharedPreferences("library",0).edit().remove("candidate").apply(); applying=null;
            message("The system live wallpaper picker is unavailable on this device.");
        }
    }
    private void editor() {
        page(!full); preview=new Preview(new Picture(scene));
        if(full) {
            frame.removeAllViews(); frame.addView(preview,new FrameLayout.LayoutParams(-1,-1));
            Button close=button("Close preview",false,()->{full=false;editor();});
            FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,dp(48),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            p.bottomMargin=dp(20); frame.addView(close,p); return;
        }
        add(button("‹   Collection",false,this::library),48,0);
        add(text(scene.name(),32,ink,true),-2,18);
        preview.setBackground(shape(pale,18)); preview.setClipToOutline(true); add(preview,320,10);
        add(button("Full-screen preview",false,()->{full=true;editor();}),48,8);
        add(button("Apply wallpaper",true,this::applyScene),52,8);
        add(text("Finish",25,ink,true),-2,22);
        Switch original=new Switch(this); original.setText("Compare original"); original.setTextColor(ink); original.setChecked(compare);
        original.setOnCheckedChangeListener((v,c)->{compare=c;preview.invalidate();}); add(original,48,0);
        slider("Enhancement","enhance",65); slider("Motion intensity","motion",55); slider("Animation speed","speed",42);
        add(text("Effects",25,ink,true),-2,18);
        toggle("Water ripples",1); toggle("Foliage sway",2); toggle("Sky drift",4); toggle("Ambient light",8);
        slider("Horizontal framing","frameX",Math.round(scene.focusX*100));
        slider("Vertical framing","frameY",Math.round(scene.focusY*100));
        Switch eco=new Switch(this); eco.setText("Battery-friendly frame rate"); eco.setTextColor(ink);
        eco.setChecked(scene.get("quality",1)==0); eco.setOnCheckedChangeListener((v,c)->scene.prefs.edit().putInt("quality",c?0:1).apply()); add(eco,48,6);
        add(button("Rename scene",false,()->{
            EditText input=new EditText(this); input.setSingleLine(); input.setText(scene.name());
            new AlertDialog.Builder(this).setTitle("Scene name").setView(input).setNegativeButton("Cancel",null)
                .setPositiveButton("Save",(d,w)->{String name=input.getText().toString().trim(); if(!name.isEmpty()) scene.prefs.edit().putString("name",name).apply();editor();}).show();
        }),48,12);
        add(button("Delete scene",false,()->{
            if(scene.id.equals(getSharedPreferences("library",0).getString("active",null))) {message("Apply another scene before deleting this wallpaper.");return;}
            new AlertDialog.Builder(this).setMessage("Delete this saved scene?").setNegativeButton("Cancel",null)
                .setPositiveButton("Delete",(d,w)->{Scene.erase(new File(Scene.root(this),scene.id));deleteSharedPreferences("scene-"+scene.id);library();}).show();
        }),48,8);
    }
    private void slider(String name,String key,int fallback) {
        int value=scene.get(key,fallback); TextView label=text(name+"   "+value+"%",15,ink,false); add(label,-2,10);
        SeekBar bar=new SeekBar(this); bar.setContentDescription(name); bar.setProgress(value);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int v,boolean user) {
                label.setText(name+"   "+v+"%"); scene.prefs.edit().putInt(key,v).apply();
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        }); add(bar,48,0);
    }
    private void toggle(String name,int flag) {
        Switch s=new Switch(this); s.setText(name); s.setTextColor(ink); s.setChecked((scene.get("effects",15)&flag)!=0);
        s.setOnCheckedChangeListener((v,on)->{int bits=scene.get("effects",15);scene.prefs.edit().putInt("effects",on?bits|flag:bits&~flag).apply();});
        add(s,48,0);
    }
    @Override public void onBackPressed() {
        if(task!=null) {super.onBackPressed();return;}
        if(full){full=false;editor();} else if(scene!=null)library(); else super.onBackPressed();
    }
    private final class Preview extends View {
        final Picture image;
        Preview(Picture p) {super(Studio.this);image=p;setContentDescription("Live scene preview");}
        @Override protected void onDraw(Canvas c) {
            image.draw(c,compare);
            if(isShown() && getWindowVisibility()==VISIBLE && !compare) postInvalidateDelayed(image.delay(getSystemService(PowerManager.class)));
        }
        @Override protected void onWindowVisibilityChanged(int visibility) {
            super.onWindowVisibilityChanged(visibility); if(image!=null && visibility==VISIBLE) {image.resume();invalidate();}
        }
    }
}
