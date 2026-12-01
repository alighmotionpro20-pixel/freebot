package libdarktunnel;

import go.Seq;
import java.util.Arrays;

public final class Rb implements Seq.Proxy {
    private final int refnum;

    static {
        Libdarktunnel.touch();
    }

    public Rb(int i) {
        this.refnum = i;
        Seq.trackGoRef(i, this);
    }

    private static native int __New();

    public native boolean a();

    public native long b();

    public native String c();

    public native String d();

    public native String e();

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof Rb)) {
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

    public String toString() {
        return "Rb{}";
    }

    public Rb() {
        int __New = __New();
        this.refnum = __New;
        Seq.trackGoRef(__New, this);
    }
}
