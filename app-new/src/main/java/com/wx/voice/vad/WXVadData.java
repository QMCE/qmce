package com.wx.voice.vad;

import java.util.ArrayList;

/**
 * Result block returned by the VAD native calls.
 *
 * ABI class: libwx-asr-vad.so resolves this class name, the RET_STATE/blocksize/
 * online_odata fields and the OutDataInit/OfflineOutDataInit/OfflineOutDataAdd
 * methods by name (see issue #25). Keep the names intact.
 *
 * Reconstructed from app-new/libs/source.jar (com/wx/voice/vad/WXVadData.class).
 * The one deliberate deviation: {@code offline_odata} starts as an empty list
 * instead of null, so the Java-side consumers in
 * com.tencent.qqnt.watch.ptt.translate.TranslateTask can addAll() unconditionally.
 */
@SuppressWarnings("SpellCheckingInspection")
public class WXVadData {
    public int RET_STATE;
    public long blocksize;
    public ArrayList<WXVadSeg> offline_odata = new ArrayList<>();
    public short[] online_odata;

    public void OfflineOutDataAdd(WXVadSeg seg) {
        if (offline_odata == null) {
            OfflineOutDataInit();
        }
        offline_odata.add(seg);
    }

    public void OfflineOutDataInit() {
        offline_odata = new ArrayList<>();
    }

    public void OutDataInit(int size) {
        online_odata = new short[size];
    }
}
