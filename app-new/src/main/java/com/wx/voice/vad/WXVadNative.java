package com.wx.voice.vad;

/**
 * JNI binding class for libwx-asr-vad.so (shipped in jniLibs since the 9.0.7 baseline).
 *
 * The bundled native library resolves its methods by NAME
 * (Java_com_wx_voice_vad_WXVadNative_*) and looks up WXVadParam/WXVadData/WXVadSeg
 * and their fields by name through the JNI reflection API. This class and every
 * field/method name below is ABI: never rename or repackage it. The matching
 * -keep rule lives in app-new/proguard-rules.pro.
 *
 * Reconstructed from the QQ Watch 9.0.7 base APK (app-new/libs/source.jar) after
 * it was discovered that qq-sdk.jar dropped the whole com.wx.voice.vad package
 * while keeping the classes that reference it (issue #25).
 */
@SuppressWarnings("SpellCheckingInspection")
public class WXVadNative {
    // Original bytecode has no static initializer: the native side fills these
    // constants in. Kept as plain mutable statics to stay ABI-identical.
    public static int VAD_ERROR;
    public static int VAD_OK;
    public static int VAD_SILENCE;
    public static int VAD_SPEAK;
    public static int VAD_UNKNOW;

    public native WXVadData GetOnlineProcessDataSize(long handle);

    public native long Init(String modelPath, String configPath);

    public native long InitUserParam(WXVadParam param);

    public native WXVadData OfflineProcess(long handle, short[] data, long size);

    public native WXVadData OnlineProcess(long handle, short[] data, long size, int mode);

    public native int Release(long handle);

    public native int Reset(long handle);
}
