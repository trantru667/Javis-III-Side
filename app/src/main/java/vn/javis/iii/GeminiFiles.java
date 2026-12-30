package vn.javis.iii;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Optional MediaStore import. No storage permission requests, no guessing from the last photo. */
final class GeminiFiles {
    private static final Uri IMAGES = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
    final ContentResolver resolver;
    GeminiFiles(ContentResolver r) { resolver = r; }

    long watermark() {
        try (Cursor c = resolver.query(IMAGES, new String[]{"_id"}, null,null,"_id DESC")) {
            return c == null ? -1 : c.moveToFirst() ? c.getLong(0) : 0;
        } catch (RuntimeException ignored) { return -1; }
    }

    Uri candidate(long floor, long sent) {
        if (floor < 0) return null;
        Uri item = null;
        try (Cursor c = resolver.query(IMAGES, new String[]{"_id","date_added","owner_package_name","_display_name"},
                "_id > ? AND is_pending = 0 AND is_trashed = 0 AND _size > 0 AND owner_package_name IN (?,?)",
                new String[]{Long.toString(floor),GeminiRules.APP,GeminiRules.GOOGLE}, "_id DESC")) {
            while (c != null && c.moveToNext()) {
                if (GeminiRules.freshFile(floor,c.getLong(0),c.getLong(1),sent,c.getString(2),c.getString(3))) {
                    if (item != null) return null;
                    item = ContentUris.withAppendedId(IMAGES,c.getLong(0));
                }
            }
        } catch (RuntimeException ignored) { return null; }
        return item;
    }

    GeminiPilot.Result load(Uri uri) throws IOException {
        if (uri == null || !"content".equals(uri.getScheme())) throw new IOException("Đường dẫn ảnh không hợp lệ.");
        try (InputStream in = resolver.openInputStream(uri);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (in == null) throw new IOException("Không mở được ảnh.");
            byte[] buffer = new byte[32768];
            for (int n; (n = in.read(buffer)) != -1;) {
                if (n + out.size() > 24*1024*1024) throw new IOException("Ảnh vượt quá 24 MiB.");
                out.write(buffer,0,n);
            }
            byte[] data = out.toByteArray();
            BitmapFactory.Options meta = new BitmapFactory.Options();
            meta.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data,0,data.length,meta);
            if (meta.outWidth <= 0 || meta.outHeight <= 0 || (long)meta.outWidth * meta.outHeight > 68000000L ||
              !("image/png".equals(meta.outMimeType) || "image/jpeg".equals(meta.outMimeType) || "image/webp".equals(meta.outMimeType)))
                throw new IOException("Hãy chọn ảnh PNG, JPEG hoặc WebP hợp lệ.");
            return new GeminiPilot.Result(data,meta.outMimeType,null);
        }
    }
}
