package app.volumeosd;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Tiny setup screen: grant the overlay permission, then Start/Stop the service.
 * Built entirely in code — no XML layouts, no AndroidX, nothing extra.
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (24 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(pad, pad, pad, pad);

        TextView tv = new TextView(this);
        tv.setText("Volume OSD\n\n"
                + "Shows the media volume % on screen — over any app, including fullscreen games — "
                + "whenever you change the volume.\n\n"
                + "1) Tap \"Grant overlay permission\" and allow it.\n"
                + "2) Tap \"Start\". It runs as a persistent service.\n"
                + "3) For gaming, also disable battery optimization for this app.");
        tv.setTextSize(16);
        tv.setPadding(0, 0, 0, pad);

        Button grant = new Button(this);
        grant.setText("Grant overlay permission");
        grant.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } else {
                Toast.makeText(this, "Overlay permission already granted", Toast.LENGTH_SHORT).show();
            }
        });

        Button start = new Button(this);
        start.setText("Start");
        start.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Grant the overlay permission first", Toast.LENGTH_LONG).show();
                return;
            }
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                       != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
            Intent svc = new Intent(this, VolumeService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
            else startService(svc);
            Toast.makeText(this, "Volume OSD started", Toast.LENGTH_SHORT).show();
        });

        Button stop = new Button(this);
        stop.setText("Stop");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, VolumeService.class));
            Toast.makeText(this, "Volume OSD stopped", Toast.LENGTH_SHORT).show();
        });

        root.addView(tv);
        root.addView(grant);
        root.addView(start);
        root.addView(stop);
        setContentView(root);
    }
}
