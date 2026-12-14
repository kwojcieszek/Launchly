package pl.launchly.services;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Log;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
import pl.launchly.configuration.ConfigCodec;
import pl.launchly.utils.Files;

public final class LogoManager implements ConfigCodec.Images {
    private static final int LIMIT = 4 * 1024 * 1024;
    private final Context context;
    private final File directory;

    public LogoManager(Context context) {
        this.context = context;
        directory = new File(context.getFilesDir(), "images");
    }

    public String importImage(Uri uri, boolean logo) throws Exception {
        return store(Files.read(context.getContentResolver().openInputStream(uri), LIMIT), logo);
    }

    @Override public byte[] read(String key) throws IOException {
        return Files.read(new AtomicFile(new File(directory, key)).openRead(), LIMIT);
    }

    @Override public String store(byte[] bytes, boolean logo) throws Exception {
        if (bytes.length > LIMIT) throw new IOException("Image too large");
        decode(bytes, logo).recycle();
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder key = new StringBuilder();
        for (byte b : hash) key.append(Integer.toHexString((b & 255) + 256).substring(1));
        Files.write(new AtomicFile(new File(directory, key.toString())), bytes);
        return key.toString();
    }

    public Bitmap load(String key, boolean logo) {
        if (key.isEmpty()) return null;
        try {
            return decode(read(key), logo);
        } catch (Exception e) {
            Log.w("Launchly", "Cannot read private image", e);
            return null;
        }
    }

    private Bitmap decode(byte[] data, boolean logo) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, options);
        int edge = Math.max(options.outWidth, options.outHeight);
        if (!Arrays.asList("image/png", "image/jpeg", "image/webp").contains(options.outMimeType)
                || edge > 12000 || edge <= 0) throw new IOException("Unsupported image");
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (edge / options.inSampleSize > (logo ? 1024 : 2048)) options.inSampleSize *= 2;
        Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length, options);
        if (bitmap == null) throw new IOException("Corrupt image");
        return bitmap;
    }

    public void prune(String logo, String wallpaper) {
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (!file.getName().equals(logo) && !file.getName().equals(wallpaper)
                    && !file.delete()) Log.w("Launchly", "Image cleanup failed");
        }
    }
}
