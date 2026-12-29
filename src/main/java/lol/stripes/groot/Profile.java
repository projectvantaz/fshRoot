package lol.stripes.groot;

import java.io.IOException;
import java.util.HashMap;

/* JADX INFO: loaded from: classes.dex */
final class Profile {
    private static final String[] KEYS = {"name", "codename", "kernel", "build", "runner", "args", "ctype", "code"};
    final String args;
    final String build;
    final String code;
    final String codename;
    final long ctype;
    final String id;
    final String kernel;
    final String name;
    final String runner;

    private Profile(String str, String str2, String str3, String str4, String str5, String str6, String str7, long j, String str8) {
        this.id = str;
        this.name = str2;
        this.codename = str3;
        this.kernel = str4;
        this.build = str5;
        this.runner = str6;
        this.args = str7;
        this.ctype = j;
        this.code = str8;
    }

    static Profile parse(String str, String str2) throws IOException {
        if (str == null || !str.matches("[a-z0-9][a-z0-9._-]{0,47}")) {
            throw new IOException("bad profile id: " + str);
        }
        HashMap map = new HashMap();
        for (String str3 : str2.split("\n")) {
            String strTrim = str3.trim();
            if (!strTrim.isEmpty() && !strTrim.startsWith("#")) {
                int iIndexOf = strTrim.indexOf(61);
                if (iIndexOf <= 0) {
                    throw new IOException("profile " + str + ": line is not key=value: " + strTrim);
                }
                String strTrim2 = strTrim.substring(0, iIndexOf).trim();
                if (map.put(strTrim2, strTrim.substring(iIndexOf + 1).trim()) != null) {
                    throw new IOException("profile " + str + ": duplicate key " + strTrim2);
                }
            }
        }
        for (String str4 : KEYS) {
            String str5 = (String) map.get(str4);
            if (str5 == null || str5.isEmpty()) {
                throw new IOException("profile " + str + ": missing " + str4);
            }
        }
        if (map.size() != KEYS.length) {
            throw new IOException("profile " + str + ": unknown key");
        }
        String str6 = (String) map.get("name");
        String str7 = (String) map.get("codename");
        String str8 = (String) map.get("kernel");
        String str9 = (String) map.get("build");
        String str10 = (String) map.get("runner");
        String str11 = (String) map.get("args");
        String str12 = (String) map.get("ctype");
        String str13 = (String) map.get("code");
        if (!str6.matches("[\\x20-\\x7e]{1,40}")) {
            throw new IOException("profile " + str + ": bad name");
        }
        if (!str7.matches("[A-Za-z0-9_.-]{1,32}")) {
            throw new IOException("profile " + str + ": bad codename");
        }
        if (!str8.matches("[A-Za-z0-9._+-]{1,64}")) {
            throw new IOException("profile " + str + ": bad kernel");
        }
        if (!str9.matches("[A-Za-z0-9._-]{1,32}")) {
            throw new IOException("profile " + str + ": bad build");
        }
        if (!str10.matches("[A-Za-z0-9._-]{1,48}")) {
            throw new IOException("profile " + str + ": bad runner");
        }
        if (!str11.matches("[A-Za-z0-9 ._+=-]{1,200}")) {
            throw new IOException("profile " + str + ": bad args");
        }
        if (!str12.matches("[0-9a-fA-F]{8,16}")) {
            throw new IOException("profile " + str + ": bad ctype");
        }
        try {
            long unsignedLong = Long.parseUnsignedLong(str12, 16);
            if (unsignedLong == 0) {
                throw new IOException("profile " + str + ": bad ctype");
            }
            if (str13.matches("[0-9a-f]{6,16}")) {
                return new Profile(str, str6, str7, str8, str9, str10, str11, unsignedLong, str13);
            }
            throw new IOException("profile " + str + ": bad code");
        } catch (NumberFormatException e) {
            throw new IOException("profile " + str + ": bad ctype");
        }
    }

    String label() {
        return this.name + " (" + this.codename + ", build " + this.build + ")";
    }

    boolean matches(String str, String str2, String str3) {
        return this.codename.equals(str) && this.kernel.equals(str2);
    }
}
