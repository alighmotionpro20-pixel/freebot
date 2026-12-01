package libdarktunnel;

import go.Seq;
import java.util.Arrays;

public final class Ca implements Seq.Proxy {
    private final int refnum;

    static {
        Libdarktunnel.touch();
    }

    public Ca(String str) {
        int __NewCa = __NewCa(str);
        this.refnum = __NewCa;
        Seq.trackGoRef(__NewCa, this);
    }

    private static native int __NewCa(String str);

    public native boolean a();

    public native long b();

    public native String c();

    public native String d();

    public native String e();

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof Ca)) {
            return false;
        }
        return true;
    }

    public native void err();

    public native String f();

    public native boolean g();

    public native long h();

    public int hashCode() {
        return Arrays.hashCode(new Object[0]);
    }

    public native boolean i();

    @Override
    public final int incRefnum() {
        Seq.incGoRef(this.refnum, this);
        return this.refnum;
    }

    public native boolean j();

    public native void k(String str);

    public String toString() {
        return "Ca{}";
    }

    public Ca(int i) {
        this.refnum = i;
        Seq.trackGoRef(i, this);
    }
}
