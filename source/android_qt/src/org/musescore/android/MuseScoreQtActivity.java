/*
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * muses_go - Android port of MuseScore Studio
 * https://github.com/musescore/MuseScore (upstream, GPL-3.0)
 *
 * Copyright (C) 2026 muses_go contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 as
 * published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.musescore.android;

import android.content.Context;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.provider.OpenableColumns;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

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
 * Also exposes a static {@link #copyContentUri(String)} method so the C++ side
 * (interactiveprovider.cpp) can resolve content:// URIs returned by the system
 * file picker into local cache file paths.
 *
 * Handles two cases:
 *   1. App is launched fresh with a VIEW intent — handled in onCreate().
 *   2. App is already running (singleTop) and a new VIEW intent arrives — handled in onNewIntent().
 */
public class MuseScoreQtActivity extends QtActivity {
    private static final String TAG = "MuseScoreQtActivity";

    /** Singleton reference used by static JNI-callable helpers (e.g. copyContentUri). */
    private static MuseScoreQtActivity sInstance = null;

    /** Stashed URL captured before the C++ side has registered its native callback. */
    private static String sPendingUrl = null;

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
        Uri data = intent.getData();
        if (action == null || data == null) {
            return;
        }
        if (!Intent.ACTION_VIEW.equals(action) && !Intent.ACTION_EDIT.equals(action)) {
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
     * Copy the file referenced by {@code srcUri} into the app's private cache directory.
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
     * (e.g. from Android's system file picker) into a local cache file path.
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

    /** Copy a completed export from the app cache to a document selected with SAF. */
    public static boolean copyFileToContentUri(String uriString, String filePath) {
        if (sInstance == null) {
            Log.e(TAG, "copyFileToContentUri: no activity instance available");
            return false;
        }
        Uri destination = Uri.parse(uriString);
        File source = new File(filePath);
        if ("musescore-download".equals(destination.getScheme())) {
            return saveExportToDocuments(source, destination.getLastPathSegment());
        }
        // Qt's Android file dialog returns the document URI as a string. Preserve
        // the picker grant before the dialog/activity lifecycle drops its transient
        // access, so the later export copy can write to the selected document.
        try {
            sInstance.getContentResolver().takePersistableUriPermission(destination,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (SecurityException e) {
            // Some document providers grant only temporary access. Keep using that
            // grant if available and report the actual write result below.
            Log.w(TAG, "copyFileToContentUri: destination grant is not persistable: " + e.getMessage());
        }
        try (FileInputStream in = new FileInputStream(source);
             OutputStream out = sInstance.getContentResolver().openOutputStream(destination, "wt")) {
            if (out == null) {
                Log.e(TAG, "copyFileToContentUri: could not open destination");
                return false;
            }
            byte[] buffer = new byte[8192];
            int read;
            long totalBytes = 0;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                totalBytes += read;
            }
            out.flush();
            if (totalBytes == 0 || totalBytes != source.length()) {
                Log.e(TAG, "copyFileToContentUri: source copy incomplete; copied=" + totalBytes
                        + " source=" + source.length());
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "copyFileToContentUri: copy failed: " + e.getMessage(), e);
            return false;
        }

        // SAF providers can accept a stream but leave a zero-length document behind.
        // Read it back before telling the export flow that it succeeded.
        try (InputStream check = sInstance.getContentResolver().openInputStream(destination)) {
            if (check == null) {
                Log.e(TAG, "copyFileToContentUri: could not verify destination");
                return false;
            }
            byte[] buffer = new byte[8192];
            long writtenBytes = 0;
            int read;
            while ((read = check.read(buffer)) != -1) {
                writtenBytes += read;
            }
            if (writtenBytes != source.length()) {
                Log.e(TAG, "copyFileToContentUri: destination verification failed; read=" + writtenBytes
                        + " source=" + source.length());
                return false;
            }
            Log.i(TAG, "copyFileToContentUri: verified " + writtenBytes + " bytes in selected document");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "copyFileToContentUri: destination verification failed: " + e.getMessage(), e);
            return false;
        }
    }

    /** Save an export through MediaStore into Documents/MuseScore on Android 10+. */
    private static boolean saveExportToDocuments(File source, String requestedName) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Log.e(TAG, "saveExportToDocuments: MediaStore export requires Android 10 or later");
            return false;
        }

        String displayName = (requestedName == null || requestedName.isEmpty())
                ? source.getName() : requestedName;
        String extension = displayName.contains(".")
                ? displayName.substring(displayName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        String mimeType = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
        if (mimeType == null) {
            mimeType = "application/octet-stream";
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, displayName);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOCUMENTS + "/MuseScore");
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);

        Uri destination = null;
        try {
            destination = sInstance.getContentResolver().insert(
                    MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values);
            if (destination == null) {
                Log.e(TAG, "saveExportToDocuments: MediaStore refused to create the export");
                return false;
            }
            try (FileInputStream in = new FileInputStream(source);
                 OutputStream out = sInstance.getContentResolver().openOutputStream(destination, "wt")) {
                if (out == null) {
                    throw new java.io.IOException("Could not open MediaStore export");
                }
                byte[] buffer = new byte[8192];
                int read;
                long totalBytes = 0;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    totalBytes += read;
                }
                out.flush();
                if (totalBytes == 0 || totalBytes != source.length()) {
                    throw new java.io.IOException("Incomplete MediaStore export: " + totalBytes
                            + " of " + source.length() + " bytes");
                }
            }

            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            sInstance.getContentResolver().update(destination, values, null, null);

            try (InputStream check = sInstance.getContentResolver().openInputStream(destination)) {
                if (check == null) {
                    throw new java.io.IOException("Could not verify MediaStore export");
                }
                byte[] buffer = new byte[8192];
                long verifiedBytes = 0;
                int read;
                while ((read = check.read(buffer)) != -1) {
                    verifiedBytes += read;
                }
                if (verifiedBytes != source.length()) {
                    throw new java.io.IOException("MediaStore verification failed: " + verifiedBytes
                            + " of " + source.length() + " bytes");
                }
            }
            Log.i(TAG, "saveExportToDocuments: verified " + source.length()
                    + " bytes at Documents/MuseScore/" + displayName);
            sInstance.runOnUiThread(() -> Toast.makeText(sInstance,
                    "Exported to Documents/MuseScore", Toast.LENGTH_LONG).show());
            return true;
        } catch (Exception e) {
            if (destination != null) {
                sInstance.getContentResolver().delete(destination, null, null);
            }
            Log.e(TAG, "saveExportToDocuments: failed: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Print a PDF file using Android's system PrintManager.
     *
     * This opens the Android system print dialog, allowing the user to:
     *   - Select a printer (including "Save as PDF" virtual printer)
     *   - Choose page range, copies, paper size, orientation
     *   - Send directly to a network/cloud printer
     *
     * The pre-generated PDF file bytes are streamed to the print framework
     * via a PrintDocumentAdapter that copies the file content to the
     * framework's ParcelFileDescriptor.
     *
     * @param pdfPath  Absolute path to the pre-generated PDF file
     * @param jobName  Human-readable name for the print job
     */
    public static void printPdf(String pdfPath, String jobName) {
        if (sInstance == null) {
            Log.e(TAG, "printPdf: no activity instance available");
            return;
        }
        try {
            File pdfFile = new File(pdfPath);
            if (!pdfFile.exists() || pdfFile.length() == 0) {
                Log.e(TAG, "printPdf: PDF file missing or empty: " + pdfPath);
                return;
            }
            Log.i(TAG, "printPdf: file=" + pdfPath + " size=" + pdfFile.length());

            final File finalPdfFile = pdfFile;
            final String finalJobName = (jobName != null && !jobName.isEmpty()) ? jobName : "MuseScore Score";

            PrintManager printManager = (PrintManager) sInstance.getSystemService(Context.PRINT_SERVICE);

            PrintDocumentAdapter adapter = new PrintDocumentAdapter() {
                @Override
                public void onLayout(PrintAttributes oldAttributes,
                                    PrintAttributes newAttributes,
                                    CancellationSignal cancellationSignal,
                                    PrintDocumentAdapter.LayoutResultCallback callback,
                                    Bundle extras) {
                    if (cancellationSignal.isCanceled()) {
                        callback.onLayoutCancelled();
                        return;
                    }
                    PrintDocumentInfo info = new PrintDocumentInfo.Builder(finalJobName)
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                            .build();
                    callback.onLayoutFinished(info, true);
                }

                @Override
                public void onWrite(PageRange[] pages,
                                    ParcelFileDescriptor destination,
                                    CancellationSignal cancellationSignal,
                                    PrintDocumentAdapter.WriteResultCallback callback) {
                    FileInputStream in = null;
                    OutputStream out = null;
                    try {
                        in = new FileInputStream(finalPdfFile);
                        out = new FileOutputStream(destination.getFileDescriptor());
                        byte[] buffer = new byte[8192];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            if (cancellationSignal.isCanceled()) {
                                callback.onWriteCancelled();
                                return;
                            }
                            out.write(buffer, 0, read);
                        }
                        out.flush();
                        callback.onWriteFinished(new PageRange[] { PageRange.ALL_PAGES });
                    } catch (Exception e) {
                        Log.e(TAG, "printPdf: onWrite error: " + e.getMessage(), e);
                        callback.onWriteFailed(e.getMessage());
                    } finally {
                        if (in != null) {
                            try { in.close(); } catch (Exception ignored) {}
                        }
                        if (out != null) {
                            try { out.close(); } catch (Exception ignored) {}
                        }
                    }
                }
            };

            PrintAttributes attrs = new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(new PrintAttributes.Resolution("default", "default", 300, 300))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build();

            printManager.print(finalJobName, adapter, attrs);
            Log.i(TAG, "printPdf: print job submitted");
        } catch (Exception e) {
            Log.e(TAG, "printPdf: error: " + e.getMessage(), e);
        }
    }
}
