package studio.stillwater.app;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
import java.util.UUID;
import java.util.function.Consumer;

final class Importer {
    static String create(Context ctx, Uri uri, Consumer<String> progress) throws IOException {
        progress.accept("Reading image…");
        Bitmap src = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.getContentResolver(), uri),
            (decoder, info, source) -> {
                int w=info.getSize().getWidth(), h=info.getSize().getHeight();
                float scale=Math.min(Math.min(1f, 1920f / Math.max(w,h)), (float)Math.sqrt(2073600.0 / ((double)w*h)));
                decoder.setTargetSize(Math.max(1,Math.round(w*scale)), Math.max(1,Math.round(h*scale)));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
            });
        String id = System.currentTimeMillis()+"-"+UUID.randomUUID();
        File root = Scene.root(ctx), temp = new File(root,"."+id);
        if (!temp.mkdirs()) throw new IOException("Unable to create the scene folder.");
        try {
            save(src,new File(temp,"source.jpg"));
            progress.accept("Identifying subjects on your device…");
            boolean[] mask = Segmenter.foreground(ctx,src);
            progress.accept("Mapping movement…");
            field(src,mask,new File(temp,"field"));
            progress.accept("Balancing light and detail…");
            Bitmap result = enhance(src);
            save(result,new File(temp,"finish.jpg"));
            result.recycle();
            Bitmap thumb=Bitmap.createScaledBitmap(src,Math.max(1,src.getWidth()*240/Math.max(src.getWidth(),src.getHeight())),
                Math.max(1,src.getHeight()*240/Math.max(src.getWidth(),src.getHeight())),true);
            save(thumb,new File(temp,"thumb.jpg"));
            if (thumb!=src) thumb.recycle();
            if (!temp.renameTo(new File(root,id))) throw new IOException("Unable to finish saving.");
            return id;
        } finally { src.recycle(); Scene.erase(temp); }
    }
    private static void save(Bitmap b, File f) throws IOException {
        try (OutputStream out = new FileOutputStream(f)) {
            if (!b.compress(Bitmap.CompressFormat.JPEG,95,out)) throw new IOException("Image encoding failed.");
        }
    }
    private static void field(Bitmap b, boolean[] mask, File file) throws IOException {
        double sx=0,sy=0; int subjects=0, side=Segmenter.SIDE;
        for (int i=0;i<mask.length;i++) if(mask[i]) { sx+=i%side; sy+=i/side; subjects++; }
        byte[] material=new byte[Field.COUNT]; float[] weight=new float[Field.COUNT];
        for(int i=0;i<material.length;i++) {
            float x=(i%(Field.N+1))/(float)Field.N, y=(i/(Field.N+1))/(float)Field.N;
            int[] votes=new int[5]; boolean protect=false;
            for(int oy=-7;oy<=7;oy+=2) for(int ox=-7;ox<=7;ox+=2) {
                float u=Field.unit(x+ox/(float)side), v=Field.unit(y+oy/(float)side);
                protect |= mask[Math.round(v*(side-1))*side+Math.round(u*(side-1))];
                votes[Field.material(b.getPixel(Math.round(u*(b.getWidth()-1)),Math.round(v*(b.getHeight()-1))),v)]++;
            }
            int best=0;
            for(int k:new int[]{1,2,4}) if(votes[k]>votes[best]) best=k;
            if(!protect && best!=0 && x>0 && y>0 && x<1 && y<1) {
                material[i]=(byte)best; weight[i]=Field.unit((votes[best]/64f-.45f)*1.8f);
            }
        }
        try(DataOutputStream out=new DataOutputStream(new FileOutputStream(file))) {
            out.writeFloat(subjects>0?(float)(sx/subjects/(side-1)):.5f);
            out.writeFloat(subjects>0?(float)(sy/subjects/(side-1)):.5f);
            out.write(material); for(float value:weight) out.writeFloat(value);
        }
    }
    private static Bitmap enhance(Bitmap b) {
        int w=b.getWidth(),h=b.getHeight(); int[] p=new int[w*h], out=new int[p.length];
        b.getPixels(p,0,w,0,0,w,h);
        double sum=0;
        for(int i=0;i<p.length;i+=16) sum+=((p[i]>>16&255)*.213+(p[i]>>8&255)*.715+(p[i]&255)*.072);
        double lift=Math.max(-12,Math.min(12,(118-sum/((p.length+15)/16))*.20));
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int i=y*w+x, pixel=0xff000000;
            for(int shift=0;shift<=16;shift+=8) {
                int v=p[i]>>shift&255;
                int mean=((p[y*w+Math.max(0,x-1)]>>shift&255)+(p[y*w+Math.min(w-1,x+1)]>>shift&255)
                    +(p[Math.max(0,y-1)*w+x]>>shift&255)+(p[Math.min(h-1,y+1)*w+x]>>shift&255))/4;
                int d=v-mean;
                double detail=Math.abs(d)<4 ? -d*.25 : Math.max(-5,Math.min(5,d*.17));
                int c=(int)Math.round(v+lift*4*v*(255-v)/65025+(v-128)*.024+detail);
                pixel|=Math.max(0,Math.min(255,c))<<shift;
            }
            out[i]=pixel;
        }
        return Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888);
    }
}
