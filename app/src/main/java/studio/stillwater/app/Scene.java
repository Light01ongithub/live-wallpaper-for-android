package studio.stillwater.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import java.io.*;
import java.util.*;

final class Scene {
    final String id;
    final Bitmap original, enhanced;
    final byte[] materials = new byte[Field.COUNT];
    final float[] weights = new float[Field.COUNT];
    final SharedPreferences prefs;
    final float focusX, focusY;
    Scene(Context ctx, String id) throws IOException {
        this.id = id;
        File dir = new File(root(ctx), id);
        original = BitmapFactory.decodeFile(new File(dir, "source.jpg").getPath());
        enhanced = BitmapFactory.decodeFile(new File(dir, "finish.jpg").getPath());
        if (original == null || enhanced == null) throw new IOException("The saved images could not be opened.");
        try (DataInputStream in = new DataInputStream(new FileInputStream(new File(dir,"field")))) {
            focusX = in.readFloat(); focusY = in.readFloat(); in.readFully(materials);
            for (int i=0; i<weights.length; i++) weights[i] = in.readFloat();
        }
        prefs = ctx.getSharedPreferences("scene-"+id, 0);
    }
    static File root(Context c) { return new File(c.getFilesDir(),"collection"); }
    static String[] list(Context c) {
        String[] ids = root(c).list((d,s)->s.matches("[0-9]+-[a-f0-9-]+"));
        if (ids == null) return new String[0];
        Arrays.sort(ids, Collections.reverseOrder());
        return ids;
    }
    static void erase(File dir) {
        File[] files = dir.listFiles();
        if (files != null) for (File file : files) file.delete();
        dir.delete();
    }
    int get(String key, int fallback) { return prefs.getInt(key, fallback); }
    String name() { return prefs.getString("name","Untitled scene"); }
}
