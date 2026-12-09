package com.floatsound.volume;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Handler;
import android.provider.Settings;
import android.widget.Toast;

/** Shared ringer-mode helpers used by both FloatingService and SoundTileService. */
final class SoundModeHelper {

    private SoundModeHelper() {}

    /** 0 = ring, 1 = vibrate, 2 = silent (muted ring also reads as silent). */
    static int currentMode(AudioManager audio) {
        try {
            if (audio == null) return 0;
            int rm = audio.getRingerMode();
            if (rm == AudioManager.RINGER_MODE_SILENT) return 2;
            if (rm == AudioManager.RINGER_MODE_VIBRATE) return 1;
            if (audio.isStreamMute(AudioManager.STREAM_RING)) return 2;
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    static void askForDnd(Context ctx) {
        Toast.makeText(ctx, "Allow Notification Policy Access to change Silent mode", Toast.LENGTH_LONG).show();
        try {
            Intent i = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    /**
     * Mutes STREAM_RING without enabling Do Not Disturb, so media/alarms keep playing.
     * Re-checks after 350ms because some ROMs flip a muted ring into vibrate mode.
     */
    static void setSilentNoDnd(final Context ctx, final AudioManager audio,
                               Handler handler, final Runnable onRefresh) {
        if (audio == null) return;
        try {
            audio.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        } catch (SecurityException se) {
            askForDnd(ctx);
        } catch (Exception ignored) {}
        try {
            audio.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0);
        } catch (Exception ignored) {}
        if (handler != null) {
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    try {
                        if (audio.getRingerMode() == AudioManager.RINGER_MODE_VIBRATE) {
                            audio.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                        }
                        if (!audio.isStreamMute(AudioManager.STREAM_RING)) {
                            audio.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0);
                        }
                    } catch (Exception ignored) {}
                    if (onRefresh != null) onRefresh.run();
                }
            }, 350);
        }
        Toast.makeText(ctx, "Silent · calls muted", Toast.LENGTH_SHORT).show();
    }
}
