package com.wx.voice.vad;

import java.util.ArrayList;

/**
 * Byte/short helpers used by com.tencent.qqnt.watch.ptt.translate.TranslateTask
 * (only toShortArray is on the QQ path today).
 *
 * Reconstructed value-for-value from app-new/libs/source.jar
 * (com/wx/voice/vad/Utils.class), issue #25. PCM16 is little-endian here.
 */
@SuppressWarnings("SpellCheckingInspection")
public class Utils {

    /**
     * Faithful port of the original, including its quirks: the original compares
     * boxed {@link Byte} objects by reference and re-clobbers the candidate index,
     * so on any realistic input this returns -1. It is kept only for ABI parity —
     * do not build new logic on it.
     */
    @SuppressWarnings("ReferenceEquality")
    public static int finPosinArraylist(ArrayList<Byte> source, ArrayList<Byte> pattern) {
        int i = 0;
        int k = -1;
        int result = k;
        while (i <= source.size() - pattern.size()) {
            result = k;
            if (source.get(i) == pattern.get(0)) {
                int j = 0;
                result = k;
                while (j < pattern.size()) {
                    if (source.get(i + j) != pattern.get(j)) {
                        result = k;
                        break;
                    }
                    if (j == pattern.size() - 1) {
                        k = i;
                    }
                    j++;
                }
            }
            if (result != -1) {
                break;
            }
            i++;
            k = result;
        }
        return result;
    }

    public static byte[] toByteArray(short[] data) {
        int len = data.length;
        byte[] out = new byte[len << 1];
        for (int i = 0; i < len; i++) {
            int pos = i * 2;
            out[pos + 1] = (byte) (data[i] >> 8);
            out[pos] = (byte) (data[i] & 0xFF);
        }
        return out;
    }

    public static short[] toShortArray(byte[] data) {
        int len = data.length >> 1;
        short[] out = new short[len];
        for (int i = 0; i < len; i++) {
            int pos = i * 2;
            int high = data[pos + 1];
            out[i] = (short) ((data[pos] & 0xFF) | (high << 8));
        }
        return out;
    }
}
