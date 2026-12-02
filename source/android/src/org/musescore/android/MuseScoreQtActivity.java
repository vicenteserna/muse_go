package org.musescore.android;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import androidx.core.content.FileProvider;

import org.qtproject.qt.android.bindings.QtActivity;

/**
 * Custom QtActivity that captures Android VIEW intents and forwards the data URI
 * to the Qt/C++ side via a JNI native callback so QFileOpenEvent can be posted
 * on the Qt event loop.
 *
 * Because Android 11+ scoped storage blocks third-party apps from reading arbitrary
 * file:// URIs (even with READ_EXTERNAL_STORAGE), this activity first copies the
 * referenced file into the app's private cache directory using ContentResolver,
 * then passes a fresh file:// URI pointing at the private copy to the native side.
 *
 * Handles two cases:
 *   1. App is launched fresh with a VIEW intent — handled in onCreate().
 *   2. App is already running (singleTop) and a new VIEW intent arrives — handled in onNewIntent().
 */
public class MuseScoreQtActivity extends QtActivity {
    private static final String TAG = "MuseScoreQtActivity";

    /** Stashed URL captured before the C++ side has registered its native callback. */
    private static String sPendingUrl = null;

    /** Singleton reference used by static JNI-callable helpers (e.g. copyContentUri). */
    private static MuseScoreQtActivity sInstance = null;

    /**
     * Called by C++ via JNI to deliver a captured VIEW URL.
     * Implemented as a native method so Java → C++ invocation is direct.
     */
    public static native void nativeOpenUrl(String url);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sInstance = this;
        Intent intent = getIntent();
        if (intent != null) {
            captureViewIntent(intent);
        }
    }

    @Override
    protected void onDestroy() {
        sInstance = null;
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null) {
            captureViewIntent(intent);
        }
    }

    /**
     * Extract the data URI from a VIEW intent, copy the referenced file into the
     * app's private cache directory (to bypass scoped storage permission issues),
     * and dispatch the new private file:// URI to C++ via the native callback.
     *
     * If the Qt/C++ side has not registered the native method yet (e.g. during early app
     * startup), the URL is stashed in sPendingUrl for later delivery.
     */
    private void captureViewIntent(Intent intent) {
        String action = intent.getAction();
        if (action == null) {
            return;
        }

        // ACTION_VIEW / ACTION_EDIT: URI 在 intent.getData() 中
        // ACTION_SEND: URI 在 Intent.EXTRA_STREAM 中 (其他应用分享文件到此应用)
        Uri data = null;
        if (Intent.ACTION_VIEW.equals(action) || Intent.ACTION_EDIT.equals(action)) {
            data = intent.getData();
        } else if (Intent.ACTION_SEND.equals(action)) {
            data = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            Log.i(TAG, "captureViewIntent: ACTION_SEND EXTRA_STREAM=" + data);
        }

        if (data == null) {
            return;
        }
        Log.i(TAG, "captureViewIntent: action=" + action + " url=" + data.toString());

        // Copy the referenced file into the app's private cache directory so the
        // native C++ side can read it regardless of scoped storage permissions.
        Uri privateUri = copyToPrivateCache(data);
        if (privateUri == null) {
            Log.e(TAG, "captureViewIntent: failed to copy " + data + " to private cache");
            return;
        }
        String url = privateUri.toString();
        Log.i(TAG, "captureViewIntent: private url=" + url);

        // Try to deliver immediately. The native method is only available after the C++ side
        // has been loaded and registered it; if it's not yet available, stash the URL for later.
        try {
            nativeOpenUrl(url);
            Log.i(TAG, "captureViewIntent: delivered to native");
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "captureViewIntent: native not yet ready, stashing url");
            sPendingUrl = url;
        }
    }

    /**
     * Copy the file referenced by `srcUri` into the app's private cache directory.
     * Works with both content:// and file:// URIs by using ContentResolver.
     * Returns a new file:// URI pointing at the private copy, or null on failure.
     */
    private Uri copyToPrivateCache(Uri srcUri) {
        if (srcUri == null) {
            return null;
        }

        // Derive a friendly filename. For content:// URIs, the last path segment is often
        // just a numeric id (e.g. MediaStore uses "/file/1000001170"), so query
        // OpenableColumns.DISPLAY_NAME for the real file name. Falls back to the last
        // path segment, then to "imported.mscz".
        String fileName = resolveDisplayName(srcUri);
        if (fileName == null || fileName.isEmpty()) {
            String lastSegment = srcUri.getLastPathSegment();
            fileName = (lastSegment != null && !lastSegment.isEmpty()) ? lastSegment : "imported.mscz";
        }
        // Strip any path separators that may appear in the segment, keep only the file name.
        int slash = fileName.lastIndexOf('/');
        if (slash >= 0 && slash + 1 < fileName.length()) {
            fileName = fileName.substring(slash + 1);
        }
        if (fileName.isEmpty()) {
            fileName = "imported.mscz";
        }

        File outDir = new File(getCacheDir(), "imported_scores");
        if (!outDir.exists() && !outDir.mkdirs()) {
            Log.e(TAG, "copyToPrivateCache: failed to create dir " + outDir.getAbsolutePath());
            return null;
        }
        File outFile = new File(outDir, fileName);
        // If a file with the same name already exists, append a counter to avoid collisions.
        int counter = 1;
        while (outFile.exists()) {
            int dot = fileName.lastIndexOf('.');
            String base = (dot > 0) ? fileName.substring(0, dot) : fileName;
            String ext = (dot > 0) ? fileName.substring(dot) : "";
            outFile = new File(outDir, base + "_" + counter + ext);
            counter++;
        }

        InputStream in = null;
        OutputStream out = null;
        try {
            in = getContentResolver().openInputStream(srcUri);
            if (in == null) {
                // For file:// URIs, getContentResolver().openInputStream may sometimes
                // return null on certain devices — try the direct path as a fallback.
                if ("file".equals(srcUri.getScheme())) {
                    String path = srcUri.getPath();
                    if (path != null) {
                        java.io.FileInputStream fis = new java.io.FileInputStream(path);
                        in = fis;
                    }
                }
                if (in == null) {
                    Log.e(TAG, "copyToPrivateCache: openInputStream returned null for " + srcUri);
                    return null;
                }
            }
            out = new FileOutputStream(outFile);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            Log.i(TAG, "copyToPrivateCache: copied " + srcUri + " -> " + outFile.getAbsolutePath()
                       + " (" + outFile.length() + " bytes)");
            return Uri.fromFile(outFile);
        } catch (Exception e) {
            Log.e(TAG, "copyToPrivateCache: error copying " + srcUri + ": " + e.getMessage(), e);
            return null;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
            if (out != null) {
                try { out.close(); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * Resolve the human-readable display name for a content:// URI by querying
     * OpenableColumns.DISPLAY_NAME. Returns null for file:// URIs or when the
     * query fails (caller should fall back to the URI's last path segment).
     */
    private String resolveDisplayName(Uri srcUri) {
        if (srcUri == null || !"content".equals(srcUri.getScheme())) {
            return null;
        }
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(srcUri,
                    new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    return cursor.getString(idx);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "resolveDisplayName: query failed for " + srcUri + ": " + e.getMessage());
        } finally {
            if (cursor != null) {
                try { cursor.close(); } catch (Exception ignored) {}
            }
        }
        return null;
    }

    /**
     * Called by C++ after JNI registration completes. If a URL was stashed because the
     * native callback was not yet available at capture time, deliver it now.
     */
    public static void deliverPendingUrlIfAny() {
        if (sPendingUrl != null) {
            String url = sPendingUrl;
            sPendingUrl = null;
            Log.i(TAG, "deliverPendingUrlIfAny: delivering stashed url=" + url);
            nativeOpenUrl(url);
        }
    }

    /**
     * Static method callable from C++ via JNI to resolve a content:// URI
     * (e.g. from Android's system file picker for OPEN) into a local cache file path.
     *
     * @param uriString The content:// or file:// URI string to resolve
     * @return The local file path of the copied file, or null on failure
     */
    public static String copyContentUri(String uriString) {
        if (sInstance == null) {
            Log.e(TAG, "copyContentUri: no activity instance available");
            return null;
        }
        try {
            Uri srcUri = Uri.parse(uriString);
            Uri result = sInstance.copyToPrivateCache(srcUri);
            if (result != null) {
                String path = result.getPath();
                Log.i(TAG, "copyContentUri: resolved " + uriString + " -> " + path);
                return path;
            }
        } catch (Exception e) {
            Log.e(TAG, "copyContentUri: error resolving " + uriString + ": " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Static method callable from C++ via JNI to copy a local file to a content:// URI
     * (e.g. from Android's system file picker for CREATE/SAVE).
     *
     * Uses ContentResolver.openOutputStream() to write the file content to the destination.
     *
     * @param localPath  The local file path to copy from
     * @param destUriString The content:// URI string to copy to
     * @return true on success, false on failure
     */
    public static boolean copyFileToContentUri(String localPath, String destUriString) {
        if (sInstance == null) {
            Log.e(TAG, "copyFileToContentUri: no activity instance available");
            return false;
        }
        InputStream in = null;
        OutputStream out = null;
        try {
            File srcFile = new File(localPath);
            if (!srcFile.exists()) {
                Log.e(TAG, "copyFileToContentUri: source file not found: " + localPath);
                return false;
            }
            Log.i(TAG, "copyFileToContentUri: copying " + localPath
                       + " (" + srcFile.length() + " bytes) -> " + destUriString);

            Uri destUri = Uri.parse(destUriString);
            out = sInstance.getContentResolver().openOutputStream(destUri);
            if (out == null) {
                Log.e(TAG, "copyFileToContentUri: openOutputStream returned null for " + destUriString);
                return false;
            }
            in = new java.io.FileInputStream(srcFile);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            Log.i(TAG, "copyFileToContentUri: success, copied " + srcFile.length() + " bytes");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "copyFileToContentUri: error copying " + localPath
                       + " -> " + destUriString + ": " + e.getMessage(), e);
            return false;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
            if (out != null) {
                try { out.close(); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * Called by C++ (errordetailsmodel.cpp) to share a crash log file via Android's
     * native share sheet (Intent.ACTION_SEND + Intent.createChooser).
     *
     * Implemented in Java (not JNI/C++) because:
     *  - this Activity is guaranteed to be the correct Context for FileProvider and startActivity
     *  - avoids JNI type-signature pitfalls (putExtra returns Intent, etc.)
     *  - Java try-catch gives clear error messages in logcat
     *
     * The file is shared as text/plain with both EXTRA_STREAM (file URI) and EXTRA_TEXT
     * (full text content) so all text-capable apps appear in the chooser.
     */
    public void shareCrashLog(String filePath, String textContent) {
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                Log.e(TAG, "shareCrashLog: file not found: " + filePath);
                return;
            }
            Log.i(TAG, "shareCrashLog: filePath=" + filePath + " size=" + file.length());

            String authority = getPackageName() + ".qtprovider";
            Uri uri = FileProvider.getUriForFile(this, authority, file);
            Log.i(TAG, "shareCrashLog: contentUri=" + uri);

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_TEXT, textContent != null ? textContent : "");
            intent.putExtra(Intent.EXTRA_SUBJECT, "muses_go Crash Report");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Intent chooser = Intent.createChooser(intent, "Share Crash Report");
            startActivity(chooser);
            Log.i(TAG, "shareCrashLog: startActivity(chooser) succeeded");
        } catch (Exception e) {
            Log.e(TAG, "shareCrashLog: failed", e);
        }
    }
}
