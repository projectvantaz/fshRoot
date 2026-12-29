package lol.stripes.groot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.junit.Test;

/** Invariants for the groot-based fsh port: exact monochrome identity and intact assets. */
public class FshPortTest {
    private static File main() {
        return new File(System.getProperty("user.dir"), "src/main");
    }

    private static boolean achromatic(String hex) {
        if (hex.length() == 6) {
            return hex.substring(0, 2).equals(hex.substring(2, 4))
                    && hex.substring(2, 4).equals(hex.substring(4, 6));
        }
        if (hex.length() == 8) {
            // #AARRGGBB — alpha may be any value, RGB must be neutral
            return hex.substring(2, 4).equals(hex.substring(4, 6))
                    && hex.substring(4, 6).equals(hex.substring(6, 8));
        }
        return false;
    }

    @Test
    public void everyDrawableColorIsAchromatic() throws Exception {
        File dir = new File(main(), "res/drawable");
        File[] xml = dir.listFiles((d, n) -> n.endsWith(".xml"));
        assertTrue(xml != null && xml.length >= 22);
        Matcher matcher = Pattern.compile("#([0-9a-fA-F]{6,8})").matcher("");
        for (File f : xml) {
            matcher.reset(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
            while (matcher.find()) {
                assertTrue(f.getName() + " has chroma: " + matcher.group(1), achromatic(matcher.group(1)));
            }
        }
    }

    @Test
    public void themeAndPaletteAreAchromatic() throws Exception {
        for (String name : new String[]{"values/colors.xml", "values/themes.xml"}) {
            String s = new String(Files.readAllBytes(new File(main(), "res/" + name).toPath()), StandardCharsets.UTF_8);
            Matcher matcher = Pattern.compile("#([0-9a-fA-F]{6,8})").matcher(s);
            while (matcher.find()) {
                assertTrue(name + " has chroma: " + matcher.group(1), achromatic(matcher.group(1)));
            }
        }
    }

    @Test
    public void everyPngResourceIsGrayscale() throws Exception {
        File res = new File(main(), "res");
        int count = 0;
        File[] files = res.listFiles();
        assertTrue(files != null);
        for (File dir : files) {
            if (!dir.isDirectory() || !dir.getName().startsWith("drawable")) {
                continue;
            }
            File[] pngs = dir.listFiles((d, n) -> n.endsWith(".png"));
            if (pngs == null) {
                continue;
            }
            for (File png : pngs) {
                assertGrayscalePng(Files.readAllBytes(png.toPath()), png.getName());
                count++;
            }
        }
        assertEquals(6, count);
    }

    @Test
    public void logoFramesComplete() throws Exception {
        File dir = new File(main(), "assets/fsh_logo");
        String meta = new String(Files.readAllBytes(new File(dir, "frames.json").toPath()), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("\"frame_count\"\\s*:\\s*(\\d+)").matcher(meta);
        assertTrue(m.find());
        int count = Integer.parseInt(m.group(1));
        assertEquals(38, count);
        for (int i = 0; i < count; i++) {
            assertTrue(new File(dir, String.format("frame_%02d.png", i)).isFile());
        }
    }

    @Test
    public void grootVaultAndNativesPresent() {
        File assets = new File(main(), "assets/vault");
        assertTrue(new File(assets, "pvm.bin").isFile());
        assertTrue(new File(assets, "p1/profile.txt.vlt").isFile());
        assertTrue(new File(assets, "p2/profile.txt.vlt").isFile());
        File libs = new File(main(), "jniLibs/arm64-v8a");
        assertTrue(new File(libs, "libgroot_core.so").length() > 100000);
        assertTrue(new File(libs, "libgroot_jni.so").length() > 5000);
    }

    @Test
    public void pvmU32DecodesBigEndian() {
        assertEquals(0x01020304, Pvm.u32(new byte[]{1, 2, 3, 4}, 0));
        assertEquals(0xff000000, Pvm.u32(new byte[]{1, 2, 3, 4, -1, 0, 0, 0}, 4));
    }

    @Test
    public void vaultKeyDerivationMatchesGroot() throws Exception {
        File vault = new File(main(), "assets/vault");
        byte[] blob = Files.readAllBytes(new File(vault, "pvm.bin").toPath());
        byte[] key = Pvm.run(Pvm.open(blob, Gen.WRAP));
        assertEquals(32, key.length);
        assertEquals("f70a4cbf273d57f7783bae746175cfcc5fec681b2df22b07a44dab7a4f0f27e5", hex(key));
        for (String id : Gen.PROFILES) {
            byte[] vlt = Files.readAllBytes(new File(new File(vault, id), "profile.txt.vlt").toPath());
            javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            c.init(javax.crypto.Cipher.DECRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key, "AES"),
                    new javax.crypto.spec.GCMParameterSpec(128, java.util.Arrays.copyOfRange(vlt, 4, 16)));
            c.updateAAD((id + "/profile.txt").getBytes(StandardCharsets.UTF_8));
            String text = new String(c.doFinal(vlt, 16, vlt.length - 16), StandardCharsets.UTF_8);
            assertTrue(text.contains("codename="));
        }
    }

    @Test
    public void rooterSha256HasNoInjectedThrow() throws Exception {
        String src = new String(Files.readAllBytes(
                new File(main(), "java/lol/stripes/groot/Rooter.java").toPath()), StandardCharsets.UTF_8);
        int start = src.indexOf("private static String sha256(File file)");
        assertTrue(start >= 0);
        int end = src.indexOf("private static boolean shellCanRead", start);
        String method = src.substring(start, end);
        assertTrue(method.contains("messageDigest.update(bArr, 0, i2);"));
        assertFalse(method.substring(method.indexOf("messageDigest.update"),
                method.indexOf("fileInputStream.close();")).contains("throw new"));
    }

    @Test
    public void firstRunDiscordRedirectIsOnceOnly() throws Exception {
        String src = new String(Files.readAllBytes(
                new File(main(), "java/lol/stripes/groot/MainActivity.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(src.contains("https://discord.gg/MKMrgryAuA"));
        assertTrue(src.contains("getSharedPreferences(\"fsh_first_run\", 0)"));
        assertTrue(src.contains("maybeOpenFirstRunDiscord()"));
    }

    @Test
    public void iconsAreCleanUniformMonochromeGlyphs() throws Exception {
        File drawables = new File(main(), "res/drawable");
        File[] icons = drawables.listFiles((dir, name) -> name.startsWith("ic_") && name.endsWith(".xml"));
        assertNotNull(icons);
        assertEquals(22, icons.length);
        Set<String> paths = new HashSet<>();
        for (File icon : icons) {
            String xml = new String(Files.readAllBytes(icon.toPath()), StandardCharsets.UTF_8);
            assertTrue(icon.getName() + " uses uniform stroke", xml.contains('"' + "1.7" + '"'));
            assertTrue(icon.getName() + " is white only", xml.contains("#FFFFFFFF") && !xml.contains("#FF000000"));
            for (String line : xml.split("\n")) {
                if (line.contains("android:pathData=")) {
                    assertTrue(icon.getName() + " has no duplicate stamped glyph", paths.add(line.trim()));
                }
            }
        }
    }

    @Test
    public void homeAndTopBarUseRestoredGrootElements() throws Exception {
        String act = new String(Files.readAllBytes(
                new File(main(), "java/lol/stripes/groot/MainActivity.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(act.contains("topRow.addView(this.nav"));
        assertTrue(act.contains("shell.addView(topRow, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64.0f)))"));
        assertTrue(act.contains("addTab(\"home\", \"Home\""));
        assertTrue(act.contains("setupStep(0)"));
        assertFalse(act.contains("class TopDock"));
        assertFalse(act.contains("dispatchHoverEvent"));
        assertFalse(act.contains("applyProgress(float t)"));
        int addTabStart = act.indexOf("private void addTab(");
        int addTabEnd = act.indexOf("private void addTop(", addTabStart);
        String addTab = act.substring(addTabStart, addTabEnd);
        assertFalse(addTab.contains("Ui.text("));
        assertFalse(addTab.contains("setOnHoverListener"));
        int startMainStart = act.indexOf("private void startMain() {");
        int startMainEnd = act.indexOf("private void startRootFlow()", startMainStart);
        String startMain = act.substring(startMainStart, startMainEnd);
        assertFalse(startMain.contains("wordmark"));
        assertFalse(startMain.contains("soundLabel"));
        int homeStart = act.indexOf("private View homePage() {");
        int homeEnd = act.indexOf("static /* synthetic */ void lambda$fillAppList$37(", homeStart);
        String home = act.substring(homeStart, homeEnd);
        assertTrue(home.contains("logoMark(100)"));
        assertTrue(home.contains("Root when the headset starts"));
        assertTrue(home.contains("Setup guide"));
        assertTrue(home.contains("new Ui.Switch(this, this.policy.autoRoot())"));
        assertFalse(home.contains("deep root console"));
        assertFalse(home.contains("System telemetry"));
        assertFalse(home.contains("fsh_water"));
        assertFalse(home.contains("fsh_fish"));
    }

    @Test
    public void allSurfacesUseClassicRoundedGeometry() throws Exception {
        Pattern radius = Pattern.compile(
                "(?:Ui\\.)?box\\([^,]+,[^,]+,\\s*(?:Ui\\.)?dp\\((?:this|context),\\s*([0-9.]+)f\\)", Pattern.DOTALL);
        for (String file : new String[]{"java/lol/stripes/groot/MainActivity.java", "java/lol/stripes/groot/Ui.java"}) {
            String src = new String(Files.readAllBytes(new File(main(), file).toPath()), StandardCharsets.UTF_8);
            Matcher matcher = radius.matcher(src);
            int count = 0;
            while (matcher.find()) {
                count++;
                float dp = Float.parseFloat(matcher.group(1));
                assertTrue(file + " corner radius below classic 9dp: " + dp + "dp", dp >= 9.0f);
            }
            assertTrue(file + " has boxed surfaces", count >= 5);
        }
        String act = new String(Files.readAllBytes(
                new File(main(), "java/lol/stripes/groot/MainActivity.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(act.contains("private LinearLayout pageHead("));
        assertTrue(act.contains("‹  Back"));
        assertTrue(act.contains("private void toast("));
        assertTrue(act.contains("toast.getView()"));
        String ui = new String(Files.readAllBytes(
                new File(main(), "java/lol/stripes/groot/Ui.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(ui.contains("static final class Switch extends View"));
        assertTrue(ui.contains("canvas.drawRoundRect"));
        assertTrue(ui.contains("canvas.drawCircle"));
        assertFalse(ui.contains("2dp"));
    }

    @Test
    public void rooterFlowMatchesGrootDex() throws Exception {
        String src = new String(Files.readAllBytes(
                new File(main(), "java/lol/stripes/groot/Rooter.java").toPath()), StandardCharsets.UTF_8);
        int count = 0;
        int idx = 0;
        while ((idx = src.indexOf("Could not start the exploit: ", idx)) >= 0) {
            count++;
            idx += 10;
        }
        assertEquals(2, count);
        assertTrue(src.contains("'./sxr \" + profilePickProfile.args + str3 + Long.toHexString(j2) + \" >/data/local/tmp/.sx7k/sxexp"));
        assertFalse(src.contains("'./sxr \" + profile.args + hex(slide)"));
        assertTrue(src.contains("verify(orDefault, profilePickProfile)"));
        assertFalse(src.contains("verify(profile.build, profile)"));
        assertTrue(src.contains("setBootMarker(listener, orDefault)"));
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format("%02x", x & 0xff));
        }
        return sb.toString();
    }

    /** Minimal 8-bit non-interlaced RGB/RGBA PNG decoder using java.base only. */
    private static void assertGrayscalePng(byte[] data, String name) throws Exception {
        assertEquals(0x89504e47, readInt(data, 0));
        int off = 8;
        int width = 0;
        int height = 0;
        int colorType = 0;
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        while (off + 8 <= data.length) {
            int len = readInt(data, off);
            String type = new String(data, off + 4, 4, StandardCharsets.US_ASCII);
            int start = off + 8;
            if (type.equals("IHDR")) {
                width = readInt(data, start);
                height = readInt(data, start + 4);
                assertEquals(name + " bit depth", 8, data[start + 8] & 0xff);
                colorType = data[start + 9] & 0xff;
                assertEquals(name + " interlace", 0, data[start + 12] & 0xff);
            } else if (type.equals("IDAT")) {
                idat.write(data, start, len);
            } else if (type.equals("IEND")) {
                break;
            }
            off = start + len + 4;
        }
        assertTrue(name + " unsupported color type", colorType == 2 || colorType == 6);
        int bpp = colorType == 2 ? 3 : 4;
        int stride = width * bpp;
        Inflater inflater = new Inflater();
        inflater.setInput(idat.toByteArray());
        byte[] raw = new byte[height * (stride + 1)];
        int got = 0;
        try {
            while (got < raw.length) {
                got += inflater.inflate(raw, got, raw.length - got);
                if (inflater.finished() || inflater.needsInput()) {
                    break;
                }
            }
        } catch (DataFormatException e) {
            throw new AssertionError(name + ": " + e.getMessage(), e);
        } finally {
            inflater.end();
        }
        assertEquals(name + " truncated", raw.length, got);
        byte[] prev = new byte[stride];
        byte[] cur = new byte[stride];
        for (int y = 0; y < height; y++) {
            int row = y * (stride + 1);
            int filter = raw[row] & 0xff;
            for (int i = 0; i < stride; i++) {
                int x = raw[row + 1 + i] & 0xff;
                int a = i >= bpp ? cur[i - bpp] & 0xff : 0;
                int b = prev[i] & 0xff;
                int c = i >= bpp ? prev[i - bpp] & 0xff : 0;
                int value;
                switch (filter) {
                    case 0: value = x; break;
                    case 1: value = (x + a) & 0xff; break;
                    case 2: value = (x + b) & 0xff; break;
                    case 3: value = (x + ((a + b) >> 1)) & 0xff; break;
                    case 4:
                        int p = a + b - c;
                        int pa = Math.abs(p - a);
                        int pb = Math.abs(p - b);
                        int pc = Math.abs(p - c);
                        int pr = pa <= pb && pa <= pc ? a : (pb <= pc ? b : c);
                        value = (x + pr) & 0xff;
                        break;
                    default: throw new AssertionError(name + " bad PNG filter " + filter);
                }
                cur[i] = (byte) value;
            }
            for (int i = 0; i < stride; i += bpp) {
                int r = cur[i] & 0xff;
                int g = cur[i + 1] & 0xff;
                int b = cur[i + 2] & 0xff;
                assertEquals(name + " pixel (" + (i / bpp) + "," + y + ") r!=g", r, g);
                assertEquals(name + " pixel (" + (i / bpp) + "," + y + ") g!=b", g, b);
            }
            byte[] swap = prev;
            prev = cur;
            cur = swap;
        }
    }

    private static int readInt(byte[] data, int off) {
        return ((data[off] & 0xff) << 24) | ((data[off + 1] & 0xff) << 16)
                | ((data[off + 2] & 0xff) << 8) | (data[off + 3] & 0xff);
    }
}
