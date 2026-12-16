package com.savior.getuplah;

import android.Manifest;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import androidx.core.app.NotificationManagerCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import org.json.JSONException;

/** What the web page can call. */
@CapacitorPlugin(name = "Nag", permissions = {
        @Permission(alias = "notify", strings = {Manifest.permission.POST_NOTIFICATIONS})
})
public class NagPlugin extends Plugin {
    @PluginMethod
    public void sync(PluginCall call) {
        JSArray habits = call.getArray("habits");
        if (habits == null) { call.reject("habits missing"); return; }
        Nag.sync(getContext(), habits);
        call.resolve();
    }

    @PluginMethod
    public void takeDone(PluginCall call) {
        try {
            JSObject out = new JSObject();
            out.put("done", new JSArray(Nag.takeDone(getContext()).toString()));
            call.resolve(out);
        } catch (JSONException e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void permit(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33 && getPermissionState("notify") != PermissionState.GRANTED) {
            requestPermissionForAlias("notify", call, "answered");
        } else finishPermit(call);
    }

    @PermissionCallback
    private void answered(PluginCall call) { finishPermit(call); }

    private void finishPermit(PluginCall call) {
        boolean on = NotificationManagerCompat.from(getContext()).areNotificationsEnabled();
        if (on && Build.VERSION.SDK_INT >= 34
                && !getContext().getSystemService(NotificationManager.class).canUseFullScreenIntent()) {
            getActivity().startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getContext().getPackageName())));
        }
        JSObject out = new JSObject();
        out.put("granted", on);
        call.resolve(out);
    }
}
