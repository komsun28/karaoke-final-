package com.tkaraok.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.util.Base64;
import androidx.core.app.ActivityCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Locale;

@CapacitorPlugin(name = "AllFilesAccess")
public class AllFilesAccessPlugin extends Plugin {
    private volatile boolean cancelled;

    @PluginMethod
    public void checkPermission(PluginCall call) {
        boolean ok = Build.VERSION.SDK_INT >= 30
            ? Environment.isExternalStorageManager()
            : ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        call.resolve(new JSObject().put("granted", ok));
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                getActivity().startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getContext().getPackageName())));
            } catch (Exception e) {
                getActivity().startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            ActivityCompat.requestPermissions(getActivity(), new String[]{
                Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
        call.resolve();
    }

    @PluginMethod
    public void listDir(PluginCall call) {
        File[] list = new File(call.getString("path", "")).listFiles();
        if (list == null) { call.reject("เปิดโฟลเดอร์ไม่ได้"); return; }
        JSArray out = new JSArray();
        for (File f : list)
            out.put(new JSObject().put("name", f.getName()).put("type", f.isDirectory() ? "directory" : "file"));
        call.resolve(new JSObject().put("files", out));
    }

    @PluginMethod
    public void readFileB64(PluginCall call) {
        try {
            byte[] data = Files.readAllBytes(new File(call.getString("path", "")).toPath());
            call.resolve(new JSObject().put("data", Base64.encodeToString(data, Base64.NO_WRAP)));
        } catch (Exception e) { call.reject(e.getMessage()); }
    }

    @PluginMethod
    public void cancelScan(PluginCall call) { cancelled = true; call.resolve(); }

    @PluginMethod
    public void scanFolder(PluginCall call) {
        cancelled = false;
        new Thread(() -> {
            ArrayDeque<File> todo = new ArrayDeque<>();
            todo.add(new File(call.getString("path", "/storage/emulated/0")));
            JSArray batch = new JSArray();
            int files = 0, dirs = 0;
            while (!todo.isEmpty() && !cancelled) {
                File[] list = todo.poll().listFiles();
                if (list == null) continue;
                dirs++;
                for (File f : list) {
                    String n = f.getName().toLowerCase(Locale.ROOT);
                    if (f.isDirectory()) {
                        if (!n.startsWith(".") && !n.equals("android")) todo.add(f);
                    } else if (n.matches(".*\\.(emk|mid|midi|kar|mp3|wav)")) {
                        batch.put(f.getAbsolutePath());
                        files++;
                        if (batch.length() >= 1000) {
                            notifyListeners("scanBatch", new JSObject().put("files", batch));
                            batch = new JSArray();
                        }
                    }
                }
                if (dirs % 50 == 0) notifyListeners("scanProgress", new JSObject().put("files", files).put("dirs", dirs));
            }
            notifyListeners("scanBatch", new JSObject().put("files", batch));
            call.resolve(new JSObject().put("files", files).put("dirs", dirs).put("cancelled", cancelled));
        }).start();
    }
}
