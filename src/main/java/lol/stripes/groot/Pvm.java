package lol.stripes.groot;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
/* JADX INFO: loaded from: classes.dex */
final class Pvm {
    static final int ADD = 3;
    static final int EMIT = 9;
    static final int HALT = 10;
    static final int JZ = 8;
    static final int LOAD = 6;
    private static final byte[] MAGIC = "GRPVM1\u0000\u0000".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX_STEPS = 2000000;
    private static final int MEM = 512;
    static final int NOP = 0;
    private static final int OPS = 11;
    static final int POP = 2;
    static final int PUSH = 1;
    static final int ROL = 5;
    static final int STORE = 7;
    static final int XOR = 4;

    static final class Image {
        final int[] canon;
        final byte[] program;
        final byte[] salt;

        Image(byte[] bArr, int[] iArr, byte[] bArr2) {
            this.program = bArr;
            this.canon = iArr;
            this.salt = bArr2;
        }
    }

    private Pvm() {
    }

    static Image open(byte[] bArr, byte[] bArr2) throws Exception {
        if (bArr == null || bArr.length < 80) {
            throw new IllegalArgumentException("pvm: short blob");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (bArr[i] != MAGIC[i]) {
                throw new IllegalArgumentException("pvm: bad magic");
            }
        }
        int i2 = bArr[8] & 0xFF;
        if (i2 != OPS) {
            throw new IllegalArgumentException("pvm: bad opcode count");
        }
        int[] iArr = new int[256];
        Arrays.fill(iArr, -1);
        for (int i3 = 0; i3 < i2; i3++) {
            int i4 = bArr[EMIT + i3] & 0xFF;
            if (iArr[i4] != -1) {
                throw new IllegalArgumentException("pvm: duplicate opcode");
            }
            iArr[i4] = i3;
        }
        int i5 = EMIT + i2;
        int i6 = i5 + 32;
        byte[] bArrCopyOfRange = Arrays.copyOfRange(bArr, i5, i6);
        int i7 = i6 + 12;
        byte[] bArrCopyOfRange2 = Arrays.copyOfRange(bArr, i6, i7);
        byte[] bArrCopyOfRange3 = Arrays.copyOfRange(bArr, 0, i7);
        byte[] bArrCopyOfRange4 = Arrays.copyOfRange(bArr, i7, bArr.length);
        byte[] bytes = "groot.pvm.rest.v1".getBytes(StandardCharsets.US_ASCII);
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byteArrayOutputStream.write(bytes, 0, bytes.length);
        byteArrayOutputStream.write(bArrCopyOfRange, 0, bArrCopyOfRange.length);
        byteArrayOutputStream.write(bArr2, 0, bArr2.length);
        byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(byteArrayOutputStream.toByteArray());
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(2, new SecretKeySpec(bArrDigest, "AES"), new GCMParameterSpec(128, bArrCopyOfRange2));
        cipher.updateAAD(bArrCopyOfRange3);
        byte[] bArrDoFinal = cipher.doFinal(bArrCopyOfRange4);
        Arrays.fill(bArrDigest, (byte) 0);
        return new Image(bArrDoFinal, iArr, bArrCopyOfRange);
    }

    static byte[] run(Image image) throws Exception {
        return run(image.program, image.canon);
    }

    static byte[] run(byte[] bArr, int[] iArr) throws Exception {
        int[] iArr2 = new int[64];
        int[] iArr3 = new int[512];
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int i = 0;
        int iU16 = 0;
        int i2 = 0;
        while (true) {
            i++;
            if (i > MAX_STEPS) {
                throw new IllegalStateException("pvm: too many steps");
            }
            if (iU16 < 0 || iU16 >= bArr.length) {
                throw new IllegalStateException("pvm: pc out of range");
            }
            int i3 = iU16 + 1;
            switch (iArr[bArr[iU16] & 0xFF]) {
                case 0:
                    break;
                case 1:
                    if (i2 >= 64 || (iU16 = i3 + 4) > bArr.length) {
                        throw new IllegalStateException("pvm: bad push");
                    }
                    iArr2[i2] = u32(bArr, i3);
                    i2++;
                    continue;
                case 2:
                    i2--;
                    iU16 = i3;
                    continue;
                case 3:
                    i2--;
                    int i4 = i2 - 1;
                    iArr2[i4] = iArr2[i4] + iArr2[i2];
                    iU16 = i3;
                    continue;
                case 4:
                    i2--;
                    int i5 = i2 - 1;
                    iArr2[i5] = iArr2[i2] ^ iArr2[i5];
                    iU16 = i3;
                    continue;
                case ROL /* 5 */:
                    i2--;
                    int i6 = i2 - 1;
                    iArr2[i6] = Integer.rotateLeft(iArr2[i6], iArr2[i2] & 31);
                    iU16 = i3;
                    continue;
                case LOAD /* 6 */:
                    int i7 = i2 - 1;
                    iArr2[i7] = iArr3[iArr2[i7] & 511];
                    break;
                case STORE /* 7 */:
                    int i8 = i2 - 1;
                    int i9 = iArr2[i8];
                    i2 = i8 - 1;
                    iArr3[i9 & 511] = iArr2[i2];
                    iU16 = i3;
                    continue;
                case 8:
                    int target = u16(bArr, i3);
                    int fall = i3 + 2;
                    i2--;
                    if (iArr2[i2] != 0) {
                        iU16 = fall;
                        continue;
                    }
                    if (target < 0 || target >= bArr.length) {
                        throw new IllegalStateException("pvm: bad jump");
                    }
                    iU16 = target;
                    continue;
                case EMIT /* 9 */:
                    i2--;
                    byteArrayOutputStream.write(iArr2[i2] & 0xFF);
                    iU16 = i3;
                    continue;
                case HALT /* 10 */:
                    return byteArrayOutputStream.toByteArray();
                default:
                    throw new IllegalStateException("pvm: bad opcode");
            }
            iU16 = i3;
        }
    }

    private static int u16(byte[] bArr, int i) {
        return (bArr[i + 1] & 0xFF) | ((bArr[i] & 0xFF) << 8);
    }

    static int u32(byte[] bArr, int i) {
        return (bArr[i + 3] & 0xFF) | ((bArr[i] & 0xFF) << 24) | ((bArr[i + 1] & 0xFF) << 16) | ((bArr[i + 2] & 0xFF) << 8);
    }
}
