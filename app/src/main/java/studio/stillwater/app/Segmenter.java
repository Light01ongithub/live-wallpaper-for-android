package studio.stillwater.app;

import android.content.Context;
import android.graphics.Bitmap;
import java.io.*;
import java.nio.*;
import org.tensorflow.lite.Interpreter;

/** Pascal VOC foreground classes are protected as a group. */
final class Segmenter {
    static final int SIDE = 257;
    static boolean[] foreground(Context context, Bitmap photo) throws IOException {
        ByteBuffer model;
        try (InputStream input = context.getAssets().open("deeplabv3.tflite");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[16384];
            int count;
            while ((count = input.read(chunk)) != -1) bytes.write(chunk, 0, count);
            model = buffer(bytes.size());
            model.put(bytes.toByteArray()).rewind();
        }
        Bitmap small = Bitmap.createScaledBitmap(photo, SIDE, SIDE, true);
        int[] pixels = new int[SIDE*SIDE];
        small.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE);
        if (small != photo) small.recycle();
        ByteBuffer input = buffer(pixels.length * 12);
        for (int color : pixels)
            for (int shift = 16; shift >= 0; shift -= 8)
                input.putFloat(((color >> shift & 255) - 127.5f) / 127.5f);
        input.rewind();
        boolean[] mask = new boolean[pixels.length];
        try (Interpreter net = new Interpreter(model, new Interpreter.Options().setNumThreads(2))) {
            ByteBuffer scores = buffer(net.getOutputTensor(0).numBytes());
            net.run(input, scores);
            scores.rewind();
            for (int p = 0; p < mask.length; p++) {
                float background = scores.getFloat(), best = -Float.MAX_VALUE;
                for (int c = 1; c < 21; c++) best = Math.max(best, scores.getFloat());
                mask[p] = best >= background;
            }
        }
        return mask;
    }
    private static ByteBuffer buffer(int bytes) {
        return ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
    }
}
