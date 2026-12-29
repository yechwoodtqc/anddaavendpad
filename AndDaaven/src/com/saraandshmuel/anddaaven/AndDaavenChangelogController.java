package com.saraandshmuel.anddaaven;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager.NameNotFoundException;
import android.preference.PreferenceManager;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Displays the application changelog as native text. No WebView or in-app browser.
 */
public class AndDaavenChangelogController
{
    private Activity context;
    private static final String TAG = "AndDaavenChangelogController";

    public AndDaavenChangelogController(Activity context) {
        this.context = context;
        System.setProperty("log.tag." + TAG, "VERBOSE");
    }

    public void showIfNewVersion() {
        try {
            String pkg = context.getPackageName();
            PackageInfo pi = context.getPackageManager().getPackageInfo(pkg, 0);
            int curVersion = pi.versionCode;
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            int runVersion = prefs.getInt("LastRunVersion", 0);
            Log.v(TAG, "Last run check, current=" + curVersion + ", lastRunVersion=" + runVersion);
            if (runVersion < curVersion) {
                prefs.edit().putInt("LastRunVersion", curVersion).commit();
                context.runOnUiThread(new Runnable() {
                    public void run() {
                        context.showDialog(R.id.ChangelogButton);
                    }
                });
            }
        } catch (NameNotFoundException e) {
            Log.e(TAG, "Error looking up version information", e);
        }
    }

    public Dialog create() {
        Dialog changelogDialog = new Dialog(context);
        changelogDialog.setContentView(R.layout.changelog);
        changelogDialog.setTitle(context.getString(R.string.ChangelogTitle));

        TextView changelogText = (TextView) changelogDialog.findViewById(R.id.ChangelogText);
        StringBuilder html = new StringBuilder();
        try {
            InputStream input = context.getAssets().open("changelog.html");
            BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                html.append(line).append('\n');
            }
            reader.close();
            changelogText.setText(Html.fromHtml(html.toString()));
            // Deliberately do not enable LinkMovementMethod: links cannot launch a browser.
        } catch (Exception e) {
            Log.e(TAG, "Unable to load changelog text", e);
            changelogText.setText("Changelog is unavailable.");
        }

        changelogDialog.setCancelable(true);
        changelogDialog.setOwnerActivity(context);
        return changelogDialog;
    }
}
