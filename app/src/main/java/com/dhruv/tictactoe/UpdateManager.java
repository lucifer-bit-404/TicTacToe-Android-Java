package com.dhruv.tictactoe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Handles checking for latest GitHub Releases, comparing app versions,
 * downloading the latest APK in the background, and prompting package installation.
 */
public class UpdateManager {

    private static final String TAG = "UpdateManager";
    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/lucifer-bit-404/TicTacToe-Android-Java/releases/latest";
    private static final String FALLBACK_DOWNLOAD_URL = "https://github.com/lucifer-bit-404/TicTacToe-Android-Java/releases/latest/download/TicTacToe.apk";

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static File pendingApkFile = null;

    public static class ReleaseInfo {
        public final String tagName;
        public final String versionStr;
        public final String releaseNotes;
        public final String downloadUrl;

        public ReleaseInfo(String tagName, String versionStr, String releaseNotes, String downloadUrl) {
            this.tagName = tagName;
            this.versionStr = versionStr;
            this.releaseNotes = releaseNotes;
            this.downloadUrl = downloadUrl;
        }
    }

    /**
     * Checks GitHub for updates.
     * @param activity current activity
     * @param isManualCheck true if user manually clicked "Check for Updates"
     */
    public static void checkForUpdates(final Activity activity, final boolean isManualCheck) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        final AlertDialog loadingDialog;
        if (isManualCheck) {
            loadingDialog = new AlertDialog.Builder(activity)
                    .setTitle(R.string.checking_updates)
                    .setMessage(R.string.checking_updates)
                    .setCancelable(false)
                    .show();
        } else {
            loadingDialog = null;
        }

        executor.execute(() -> {
            ReleaseInfo info = fetchLatestReleaseInfo();

            mainHandler.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }

                if (loadingDialog != null && loadingDialog.isShowing()) {
                    try {
                        loadingDialog.dismiss();
                    } catch (Exception ignored) {}
                }

                if (info != null && isNewerVersion(BuildConfig.VERSION_NAME, info.versionStr)) {
                    showUpdateAvailableDialog(activity, info);
                } else if (isManualCheck) {
                    if (info == null) {
                        Toast.makeText(activity, R.string.update_error, Toast.LENGTH_SHORT).show();
                    } else {
                        new AlertDialog.Builder(activity)
                                .setTitle(R.string.up_to_date_title)
                                .setMessage(activity.getString(R.string.up_to_date_msg, BuildConfig.VERSION_NAME))
                                .setPositiveButton(R.string.yes, null)
                                .show();
                    }
                }
            });
        });
    }

    private static ReleaseInfo fetchLatestReleaseInfo() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(LATEST_RELEASE_API);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "TicTacToe-Android-App");
            conn.setRequestProperty("Accept", "application/vnd.github+json");

            int responseCode = conn.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "GitHub API returned code: " + responseCode);
                return null;
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();

            JSONObject json = new JSONObject(sb.toString());
            String tagName = json.optString("tag_name", "");
            String body = json.optString("body", "");
            String downloadUrl = null;

            JSONArray assets = json.optJSONArray("assets");
            if (assets != null && assets.length() > 0) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    String assetName = asset.optString("name", "");
                    if (assetName.endsWith(".apk")) {
                        downloadUrl = asset.optString("browser_download_url", null);
                        break;
                    }
                }
            }

            if (TextUtils.isEmpty(downloadUrl)) {
                downloadUrl = FALLBACK_DOWNLOAD_URL;
            }

            String versionStr = cleanVersionString(tagName);
            if (TextUtils.isEmpty(versionStr)) {
                versionStr = json.optString("name", "");
                versionStr = cleanVersionString(versionStr);
            }

            return new ReleaseInfo(tagName, versionStr, body, downloadUrl);
        } catch (Exception e) {
            Log.e(TAG, "Error fetching release info", e);
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static String cleanVersionString(String tag) {
        if (tag == null) return "";
        tag = tag.trim();
        if (tag.startsWith("v") || tag.startsWith("V")) {
            tag = tag.substring(1).trim();
        }
        return tag;
    }

    public static boolean isNewerVersion(String currentVersionStr, String remoteVersionStr) {
        if (TextUtils.isEmpty(remoteVersionStr)) return false;
        if (TextUtils.isEmpty(currentVersionStr)) return true;

        String[] currentParts = cleanVersionString(currentVersionStr).split("[^0-9]+");
        String[] remoteParts = cleanVersionString(remoteVersionStr).split("[^0-9]+");

        int maxLength = Math.max(currentParts.length, remoteParts.length);
        for (int i = 0; i < maxLength; i++) {
            int currentPart = 0;
            int remotePart = 0;

            if (i < currentParts.length && !currentParts[i].isEmpty()) {
                try {
                    currentPart = Integer.parseInt(currentParts[i]);
                } catch (NumberFormatException ignored) {}
            }

            if (i < remoteParts.length && !remoteParts[i].isEmpty()) {
                try {
                    remotePart = Integer.parseInt(remoteParts[i]);
                } catch (NumberFormatException ignored) {}
            }

            if (remotePart > currentPart) {
                return true;
            } else if (remotePart < currentPart) {
                return false;
            }
        }
        return false;
    }

    private static void showUpdateAvailableDialog(final Activity activity, final ReleaseInfo info) {
        String message;
        if (!TextUtils.isEmpty(info.releaseNotes)) {
            message = activity.getString(R.string.update_available_msg, info.versionStr, BuildConfig.VERSION_NAME, info.releaseNotes);
        } else {
            message = activity.getString(R.string.update_available_msg_simple, info.versionStr, BuildConfig.VERSION_NAME);
        }

        new AlertDialog.Builder(activity)
                .setTitle(R.string.update_available_title)
                .setMessage(message)
                .setPositiveButton(R.string.update_now, (dialog, which) -> downloadAndInstallApk(activity, info))
                .setNegativeButton(R.string.update_later, null)
                .show();
    }

    private static void downloadAndInstallApk(final Activity activity, final ReleaseInfo info) {
        AlertDialog progressDialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.downloading_update_title)
                .setMessage(activity.getString(R.string.downloading_update_msg, info.versionStr, 0))
                .setCancelable(false)
                .show();

        executor.execute(() -> {
            File apkFile = downloadApkFile(activity, info.downloadUrl, progress -> {
                mainHandler.post(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    if (progressDialog.isShowing()) {
                        progressDialog.setMessage(activity.getString(R.string.downloading_update_msg, info.versionStr, progress));
                    }
                });
            });

            mainHandler.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (progressDialog.isShowing()) {
                    try {
                        progressDialog.dismiss();
                    } catch (Exception ignored) {}
                }

                if (apkFile != null && apkFile.exists()) {
                    installApk(activity, apkFile);
                } else {
                    Toast.makeText(activity, R.string.update_failed, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private interface DownloadProgressListener {
        void onProgress(int progress);
    }

    private static File downloadApkFile(Context context, String urlStr, DownloadProgressListener listener) {
        HttpURLConnection conn = null;
        InputStream is = null;
        FileOutputStream fos = null;
        try {
            File targetDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (targetDir == null) {
                targetDir = new File(context.getCacheDir(), "updates");
            }
            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }

            File apkFile = new File(targetDir, "TicTacToe.apk");
            if (apkFile.exists()) {
                apkFile.delete();
            }

            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "TicTacToe-Android-App");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);

            int status = conn.getResponseCode();
            int redirectCount = 0;
            while ((status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == HttpURLConnection.HTTP_SEE_OTHER
                    || status == 307
                    || status == 308) && redirectCount < 5) {
                String newUrl = conn.getHeaderField("Location");
                if (TextUtils.isEmpty(newUrl)) break;
                conn.disconnect();
                url = new URL(newUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", "TicTacToe-Android-App");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                status = conn.getResponseCode();
                redirectCount++;
            }

            if (status != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Server returned HTTP status code: " + status);
                return null;
            }

            long contentLength = conn.getContentLength();
            is = conn.getInputStream();
            fos = new FileOutputStream(apkFile);

            byte[] buffer = new byte[8192];
            long totalRead = 0;
            int bytesRead;
            int lastProgress = -1;

            while ((bytesRead = is.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                totalRead += bytesRead;
                if (contentLength > 0 && listener != null) {
                    int progress = (int) ((totalRead * 100) / contentLength);
                    if (progress != lastProgress) {
                        lastProgress = progress;
                        listener.onProgress(progress);
                    }
                }
            }
            fos.flush();
            if (contentLength > 0 && totalRead < contentLength) {
                apkFile.delete();
                return null;
            }
            return apkFile;
        } catch (Exception e) {
            Log.e(TAG, "Error downloading APK", e);
            return null;
        } finally {
            try {
                if (fos != null) fos.close();
                if (is != null) is.close();
            } catch (Exception ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    public static void resumePendingInstall(Activity activity) {
        if (activity == null || pendingApkFile == null || !pendingApkFile.exists()) return;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || activity.getPackageManager().canRequestPackageInstalls()) {
            File file = pendingApkFile;
            pendingApkFile = null;
            installApk(activity, file);
        }
    }

    public static void installApk(Context context, File apkFile) {
        if (context == null || apkFile == null || !apkFile.exists()) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.getPackageManager().canRequestPackageInstalls()) {
                pendingApkFile = apkFile;
                if (context instanceof Activity) {
                    new AlertDialog.Builder(context)
                            .setTitle(R.string.install_perm_title)
                            .setMessage(R.string.install_perm_msg)
                            .setPositiveButton(R.string.grant_permission, (dialog, which) -> {
                                Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                                intent.setData(Uri.parse("package:" + context.getPackageName()));
                                context.startActivity(intent);
                            })
                            .setNegativeButton(R.string.cancel, (dialog, which) -> pendingApkFile = null)
                            .show();
                } else {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                    intent.setData(Uri.parse("package:" + context.getPackageName()));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                }
                return;
            }
        }

        pendingApkFile = null;

        try {
            Uri apkUri = FileProvider.getUriForFile(
                    context.getApplicationContext(),
                    context.getPackageName() + ".fileprovider",
                    apkFile
            );

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Error launching package installer", e);
            Toast.makeText(context, R.string.update_failed, Toast.LENGTH_LONG).show();
        }
    }
}
