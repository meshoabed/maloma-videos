package eg.meshoabed.maloma;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * بيقدّم الفيديوهات المحمّلة للتطبيقات التانية عن طريق content://
 * بدل file:// (اللي بيرمي FileUriExposedException من أندرويد 7 وبيوقّع المشاركة).
 * القراءة مسموحة للملفات اللي جوه فولدر share بتاع التطبيق بس.
 */
public class ShareFileProvider extends ContentProvider {

    private static final String[] COLUMNS = {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        java.util.List<String> segments = uri.getPathSegments();
        if (segments.size() == 2 && "updates".equals(segments.get(0))) {
            return "application/vnd.android.package-archive";
        }
        return "video/mp4";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File file = fileForUri(uri);
        String[] cols = (projection == null) ? COLUMNS : projection;
        MatrixCursor cursor = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) {
                row[i] = file.getName();
            } else if (OpenableColumns.SIZE.equals(cols[i])) {
                row[i] = file.length();
            } else {
                row[i] = null;
            }
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode != null && mode.contains("w")) {
            throw new FileNotFoundException("read only provider");
        }
        return ParcelFileDescriptor.open(fileForUri(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("read only provider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("read only provider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("read only provider");
    }

    private File fileForUri(Uri uri) {
        java.util.List<String> segments = uri.getPathSegments();
        if (segments.size() != 2) {
            throw new IllegalArgumentException("bad uri: " + uri);
        }
        String folder = segments.get(0);
        if (!"share".equals(folder) && !"updates".equals(folder)) {
            throw new IllegalArgumentException("bad uri: " + uri);
        }
        String name = segments.get(1);
        File base = getContext().getExternalFilesDir(null);
        if (base == null) base = getContext().getCacheDir();
        try {
            File dir = new File(base, folder).getCanonicalFile();
            File file = new File(dir, name).getCanonicalFile();
            if (!file.getPath().startsWith(dir.getPath() + File.separator)) {
                throw new IllegalArgumentException("outside the app folder: " + uri);
            }
            return file;
        } catch (IOException e) {
            throw new IllegalArgumentException("bad path: " + uri, e);
        }
    }
}
