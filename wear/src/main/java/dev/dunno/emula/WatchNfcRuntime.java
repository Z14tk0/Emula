package dev.dunno.emula;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.nfc.NfcAdapter;
import android.os.Build;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The activity, tile and stop alarm share one queue and the same recovery record. */
final class WatchNfcRuntime {
    static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private static final String WATCH_NFC_A_PROFILE = "watch_nfc_a_profile";

    // Separate from the activation report, including when the tile started the card.
    static volatile String lastResume = "";

    private WatchNfcRuntime() {}

    static boolean isGalaxyWatch7() {
        return WatchActivationPolicy.cataloguedWatch7(Build.MANUFACTURER, Build.MODEL);
    }

    static boolean isGalaxyWatchUltra2() {
        return WatchActivationPolicy.cataloguedWatchUltra2(Build.MANUFACTURER, Build.MODEL);
    }

    static boolean isWatchNfcAProfileEnabled(Context context) {
        return context.getSharedPreferences("watch_experiments", Context.MODE_PRIVATE)
                .getBoolean(WATCH_NFC_A_PROFILE, false);
    }

    static void setWatchNfcAProfileEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("watch_experiments", Context.MODE_PRIVATE)
                .edit().putBoolean(WATCH_NFC_A_PROFILE, enabled).apply();
    }

    static boolean usesWatchNfcAProfile(Context context) {
        return WatchActivationPolicy.usesWatchNfcAProfile(
                isGalaxyWatch7(), isGalaxyWatchUltra2(), isWatchNfcAProfileEnabled(context));
    }

    static boolean isRawModeForced(Context context) {
        return context.getSharedPreferences("watch_experiments", Context.MODE_PRIVATE)
                .getBoolean("force_raw_mode", false);
    }

    static void setRawModeForced(Context context, boolean forced) {
        context.getSharedPreferences("watch_experiments", Context.MODE_PRIVATE)
                .edit().putBoolean("force_raw_mode", forced).apply();
    }

    static boolean isRawAvailable(Context context) {
        boolean usesWatchProfile = usesWatchNfcAProfile(context);
        Context pollingContext = usesWatchProfile ? context.getApplicationContext() : context;
        return LegacyNfcDiagnostics.isRawNciApiAvailable(context)
                && !"UNAVAILABLE".equals(LegacyNfcController.pollingMethod(pollingContext));
    }

    static WatchNfcSession.Path path(Context context) {
        boolean usesWatchProfile = usesWatchNfcAProfile(context);
        // The tile and timed recovery have no foreground Activity.
        Context pollingContext = usesWatchProfile ? context.getApplicationContext() : context;
        return WatchActivationPolicy.select(Build.VERSION.SDK_INT,
                context.getPackageManager().hasSystemFeature("android.hardware.type.watch"),
                OemNfcController.inspectCapabilities(context).androidOemExtension,
                LegacyNfcDiagnostics.isRawNciApiAvailable(context),
                !"UNAVAILABLE".equals(LegacyNfcController.pollingMethod(pollingContext)),
                usesWatchProfile,
                isRawModeForced(context));
    }

    static boolean hasRawConsent(Context context) {
        return WatchActivationPolicy.hasConsent(Build.FINGERPRINT, context
                .getSharedPreferences("watch_experiments", Context.MODE_PRIVATE)
                .getString("rawFirmware", ""));
    }

    static void requireNfc(Context context, NfcAdapter adapter) {
        if (adapter == null) throw condition(context, WatchUiError.NFC_UNAVAILABLE, R.string.no_adapter);
        if (!adapter.isEnabled()) throw condition(context, WatchUiError.NFC_OFF, R.string.nfc_off);
        if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                != PackageManager.PERMISSION_GRANTED) {
            throw condition(context, WatchUiError.PERMISSION, R.string.grant_required);
        }
    }

    private static WatchUiError.Condition condition(Context context, WatchUiError error, int message) {
        return new WatchUiError.Condition(error, context.getString(message));
    }

    static SharedPreferences tilePreferences(Context context) {
        return context.getSharedPreferences("watch_tile", Context.MODE_PRIVATE);
    }

    static void recordTileResult(Context context, String operation, StringBuilder evidence, Exception failure) {
        String detail = failure == null ? "" : android.util.Log.getStackTraceString(failure);
        tilePreferences(context).edit().putString("lastOperation",
                operation + "\n" + evidence + detail)
                .putString("error", failure == null ? "" : failure.getMessage()).apply();
    }
}
