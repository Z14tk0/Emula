package dev.dunno.emula;

/** Watch-only activation eligibility. */
final class WatchActivationPolicy {
    private WatchActivationPolicy() {}

    static boolean cataloguedWatch7(String manufacturer, String model) {
        return RawNfcDeviceCatalog.isGalaxyWatch7(manufacturer, model)
                && RawNfcDeviceCatalog.isSupported(manufacturer, model);
    }

    static boolean cataloguedWatchUltra2(String manufacturer, String model) {
        return RawNfcDeviceCatalog.isGalaxyWatchUltra2(manufacturer, model)
                && RawNfcDeviceCatalog.isSupported(manufacturer, model);
    }

    static boolean usesWatchNfcAProfile(boolean watch7, boolean ultra2, boolean ultra2OptIn) {
        return watch7 || ultra2 && ultra2OptIn;
    }

    static WatchNfcSession.Path select(int sdk, boolean watch, boolean oem,
            boolean rawApi, boolean pollingControl) {
        return select(sdk, watch, oem, rawApi, pollingControl, false, false);
    }

    static WatchNfcSession.Path select(int sdk, boolean watch, boolean oem,
            boolean rawApi, boolean pollingControl, boolean watchNfcAProfile) {
        return select(sdk, watch, oem, rawApi, pollingControl, watchNfcAProfile, false);
    }

    static WatchNfcSession.Path select(int sdk, boolean watch, boolean oem,
            boolean rawApi, boolean pollingControl, boolean watchNfcAProfile, boolean rawForced) {
        if (sdk < 35 || !watch) return null;
        if (watchNfcAProfile && rawApi && pollingControl) return WatchNfcSession.Path.WATCH_NFC_A;
        if (rawForced && rawApi && pollingControl) return WatchNfcSession.Path.RAW;
        if (oem) return WatchNfcSession.Path.OEM;
        return rawApi && pollingControl ? WatchNfcSession.Path.RAW : null;
    }

    static boolean knownFirmware(String firmware) {
        return firmware != null && !firmware.isBlank() && !"unknown".equals(firmware);
    }

    static boolean hasConsent(String firmware, String acceptedFirmware) {
        return knownFirmware(firmware) && firmware.equals(acceptedFirmware);
    }
}
