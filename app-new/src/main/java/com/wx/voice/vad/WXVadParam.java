package com.wx.voice.vad;

/**
 * VAD parameter block handed to {@code WXVadNative.InitUserParam}.
 *
 * ABI class: libwx-asr-vad.so resolves this class name and every field below via
 * JNI (FindClass / GetFieldID). Field names, types and order must match the
 * original class from the QQ Watch 9.0.7 base APK (see issue #25); the keep rule
 * lives in app-new/proguard-rules.pro.
 *
 * Reconstructed from app-new/libs/source.jar (com/wx/voice/vad/WXVadParam.class).
 */
@SuppressWarnings("SpellCheckingInspection")
public class WXVadParam {
    public int mode;
    public int offline_max_spk_time;
    public int offline_min_nspk_time;
    public int offline_min_process_time;
    public int offline_min_sil_time;
    public int offline_min_spk_time;
    public int offline_padding_btime;
    public int offline_padding_etime;
    public boolean offline_remove_sil;
    public int offline_rtcmode;
    public int online_begin_confirm_time;
    public int online_begin_padding_ms;
    public int online_begin_win;
    public float online_cross_zero_thresh;
    public float online_end_sil_decrease_slope;
    public float online_energy_thresh;
    public int online_max_spk_time;
    public int online_output_data_size;
    public int online_rtcmode;
    public int online_sil_timeout;
    public int opt_spk_time;
    public int sample_rate;

    /** Original bytecode has an empty constructor; defaults live in GMMVADParam(). */
    public WXVadParam() {
    }

    /** Default parameter set, value-for-value identical to the original class. */
    public void GMMVADParam() {
        mode = 0;
        sample_rate = 16000;
        opt_spk_time = 20000;
        online_max_spk_time = 50000;
        online_begin_win = 500;
        online_begin_confirm_time = 350;
        online_sil_timeout = 300;
        online_energy_thresh = 10.0f;
        online_cross_zero_thresh = 0.01f;
        online_begin_padding_ms = 80;
        online_rtcmode = 2;
        online_output_data_size = 1280;
        online_end_sil_decrease_slope = -0.01f;
        offline_min_spk_time = 80;
        offline_max_spk_time = 60000;
        offline_min_nspk_time = 80;
        offline_remove_sil = true;
        offline_padding_btime = 100;
        offline_padding_etime = 100;
        offline_min_process_time = 1000;
        offline_min_sil_time = 300;
        offline_rtcmode = 2;
    }
}
