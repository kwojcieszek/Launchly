package pl.launchly.utils;

import android.util.AtomicFile;
import java.io.*;

public final class Files {
    private Files() {}

    public static byte[] read(InputStream stream, int limit) throws IOException {
        if (stream == null) throw new IOException("No input");
        try (InputStream input = stream; ByteArrayOutputStream data = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int length;
            while ((length = input.read(buffer)) != -1) {
                if (data.size() + length > limit) throw new IOException("Size limit");
                data.write(buffer, 0, length);
            }
            return data.toByteArray();
        }
    }

    public static void write(AtomicFile file, byte[] bytes) throws IOException {
        FileOutputStream out = file.startWrite();
        try {
            out.write(bytes);
            file.finishWrite(out);
        } catch (IOException e) {
            file.failWrite(out);
            throw e;
        }
    }
}
