package com.wx.voice.vad;

/**
 * One voice segment produced by the offline VAD (times in ms).
 *
 * ABI class: libwx-asr-vad.so resolves this class name and the mbtm/metm/stype/
 * stag fields by name (see issue #25). Keep the names intact.
 *
 * Reconstructed from app-new/libs/source.jar (com/wx/voice/vad/WXVadSeg.class);
 * the original had no static initializer for the ST_* constants either.
 */
@SuppressWarnings("SpellCheckingInspection")
public class WXVadSeg {
    public static int ST_NSPK;
    public static int ST_SEG;
    public static int ST_SPK;
    public static int ST_UNKNOW;

    public long mbtm;
    public long metm;
    public int stag;
    public int stype;
}
