package libdarktunnel;

import go.Seq;
import java.util.Arrays;

public final class Ma implements Seq.Proxy {
    private final int refnum;

    static {
        Libdarktunnel.touch();
    }

    public Ma(Ia ia, Ib ib, long j, String str, long j2, long j3, String str2) {
        int __NewMa = __NewMa(ia, ib, j, str, j2, j3, str2);
        this.refnum = __NewMa;
        Seq.trackGoRef(__NewMa, this);
    }

    private static native int __NewMa(Ia ia, Ib ib, long j, String str, long j2, long j3, String str2);

    public native void a(String str, String str2, String str3, long j, String str4, String str5, String str6, String str7, long j2, String str8, String str9, String str10, long j3, String str11, String str12, long j4, long j5, long j6, long j7, String str13, long j8, String str14, String str15);

    public native boolean b();

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof Ma)) {
            return false;
        }
        return true;
    }

    public int hashCode() {
        return Arrays.hashCode(new Object[0]);
    }

    @Override
    public final int incRefnum() {
        Seq.incGoRef(this.refnum, this);
        return this.refnum;
    }

    public native void start(String str);

    public native void stop();

    public String toString() {
        return "Ma{}";
    }

    public Ma(int i) {
        this.refnum = i;
        Seq.trackGoRef(i, this);
    }
}
