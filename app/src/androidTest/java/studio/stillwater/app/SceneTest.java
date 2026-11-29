package studio.stillwater.app;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.File;
import java.util.ArrayList;
import static org.junit.Assert.*;

public class SceneTest {
    @Test public void modelProtectsTheReferenceSubjects() throws Exception {
        android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();
        try (java.io.InputStream src=test.getContext().getAssets().open("segmentation_input_rotation0.jpg");
             java.io.InputStream golden=test.getContext().getAssets().open("segmentation_golden_rotation0.png")) {
            boolean[] actual=Segmenter.foreground(test.getTargetContext(),BitmapFactory.decodeStream(src));
            Bitmap expected=BitmapFactory.decodeStream(golden);
            int different=0;
            for(int i=0;i<actual.length;i++) {
                boolean foreground=Color.red(expected.getPixel(i%257,i/257))>0;
                if(actual[i]!=foreground) different++;
            }
            assertTrue("Reference foreground mismatch: "+different,different<actual.length*.015);
        }
    }
    @Test public void importedArtSurvivesReloadAndRenders() throws Exception {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        ArrayList<String> stages=new ArrayList<>();
        String id=Importer.create(c,Uri.parse("android.resource://"+c.getPackageName()+"/"+R.drawable.alpine),stages::add);
        try {
            Scene s=new Scene(c,id);
            assertEquals(4,stages.size());
            assertFalse(s.original.sameAs(s.enhanced));
            int moving=0, fixed=0;
            for(float weight:s.weights) {if(weight>0)moving++;else fixed++;}
            assertTrue(moving>0 && fixed>0);
            s.prefs.edit().putInt("motion",72).commit();
            assertEquals(72,new Scene(c,id).get("motion",0));
            Picture p=new Picture(s);
            Bitmap frame=Bitmap.createBitmap(360,640,Bitmap.Config.ARGB_8888);
            p.draw(new Canvas(frame),false);
            assertTrue(Color.alpha(frame.getPixel(180,320))>0);
            Bitmap compare=Bitmap.createBitmap(360,640,Bitmap.Config.ARGB_8888);
            p.draw(new Canvas(compare),true);
            assertFalse(compare.sameAs(frame));
        } finally {Scene.erase(new File(Scene.root(c),id));c.deleteSharedPreferences("scene-"+id);}
    }
    @Test public void missingSourceFailsWithoutPublishingAScene() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String[] before=Scene.list(c);
        try {Importer.create(c,Uri.parse("file:///missing/stillwater.jpg"),s->{});fail("missing source accepted");}
        catch(java.io.IOException expected) {assertArrayEquals(before,Scene.list(c));}
    }
}
