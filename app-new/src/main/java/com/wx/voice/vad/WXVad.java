package com.wx.voice.vad;

/**
 * Voice-activity-detection facade over {@link WXVadNative} / libwx-asr-vad.so.
 *
 * qq-sdk.jar ships com.tencent.qqnt.watch.ptt.translate.TranslateTask and
 * com.tencent.mobileqq.utils.VadHelper but dropped this package, so
 * TranslateTask.run() crashed with ClassNotFoundException: com.wx.voice.vad.WXVad
 * at the unguarded `new WXVad()` (issue #25). These classes restore the package
 * from the QQ Watch 9.0.7 base APK dump (app-new/libs/source.jar).
 *
 * Hardening over the original: every native delegation is wrapped in
 * try/catch(Throwable). On any native failure (UnsatisfiedLinkError, broken
 * library, unexpected null) the methods return the same "not initialized" codes
 * the original returned for handle == 0 — Init -> 1, process -> WXVadData with
 * RET_STATE == 1 and an empty segment list — which TranslateTask already routes
 * into its graceful "vadList is empty" callback path instead of crashing.
 */
@SuppressWarnings("SpellCheckingInspection")
public class WXVad {
    private WXVadNative gmmvad_inst;
    private long handle;

    public WXVad() {
        handle = 0L;
        try {
            gmmvad_inst = new WXVadNative();
        } catch (Throwable ignored) {
            gmmvad_inst = null;
        }
    }

    public WXVadData GetOnlineProcessDataSize() {
        long localHandle = handle;
        if (localHandle == 0L || gmmvad_inst == null) {
            return unavailableData();
        }
        try {
            WXVadData data = gmmvad_inst.GetOnlineProcessDataSize(localHandle);
            return data != null ? data : unavailableData();
        } catch (Throwable ignored) {
            return unavailableData();
        }
    }

    public int Init(WXVadParam param) {
        if (gmmvad_inst == null) {
            return 1;
        }
        try {
            long localHandle = gmmvad_inst.InitUserParam(param);
            handle = localHandle;
            return localHandle == 0L ? 1 : 0;
        } catch (Throwable ignored) {
            handle = 0L;
            return 1;
        }
    }

    public int Init(String modelPath, String configPath) {
        if (gmmvad_inst == null) {
            return 1;
        }
        try {
            long localHandle = gmmvad_inst.Init(modelPath, configPath);
            handle = localHandle;
            return localHandle == 0L ? 1 : 0;
        } catch (Throwable ignored) {
            handle = 0L;
            return 1;
        }
    }

    public WXVadData OfflineProcess(short[] data, long size) {
        long localHandle = handle;
        if (localHandle == 0L || gmmvad_inst == null) {
            return unavailableData();
        }
        try {
            WXVadData result = gmmvad_inst.OfflineProcess(localHandle, data, size);
            if (result == null) {
                return unavailableData();
            }
            if (result.RET_STATE != 1 && result.offline_odata == null) {
                result.OfflineOutDataInit();
            }
            return result;
        } catch (Throwable ignored) {
            return unavailableData();
        }
    }

    public WXVadData OnlineProcess(short[] data, long size, int mode) {
        long localHandle = handle;
        if (localHandle == 0L || gmmvad_inst == null) {
            return unavailableData();
        }
        try {
            WXVadData result = gmmvad_inst.OnlineProcess(localHandle, data, size, mode);
            return result != null ? result : unavailableData();
        } catch (Throwable ignored) {
            return unavailableData();
        }
    }

    public int Release() {
        long localHandle = handle;
        if (localHandle == 0L || gmmvad_inst == null) {
            return 1;
        }
        try {
            return gmmvad_inst.Release(localHandle);
        } catch (Throwable ignored) {
            return 1;
        }
    }

    public int Reset() {
        long localHandle = handle;
        if (localHandle == 0L || gmmvad_inst == null) {
            return 1;
        }
        try {
            return gmmvad_inst.Reset(localHandle);
        } catch (Throwable ignored) {
            return 1;
        }
    }

    /** Same shape the original returned for a zero handle: RET_STATE == 1, no segments. */
    private static WXVadData unavailableData() {
        WXVadData data = new WXVadData();
        data.RET_STATE = 1;
        return data;
    }
}
