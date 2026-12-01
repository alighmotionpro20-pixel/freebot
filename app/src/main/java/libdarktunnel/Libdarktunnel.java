package libdarktunnel;

import go.Seq;

public abstract class Libdarktunnel {

    public static final class proxyIa implements Seq.Proxy, Ia {
        private final int refnum;

        public proxyIa(int i) {
            this.refnum = i;
            Seq.trackGoRef(i, this);
        }

        @Override
        public native void a(String str);

        @Override
        public native void b(String str);

        @Override
        public native void c(String str);

        @Override
        public final int incRefnum() {
            Seq.incGoRef(this.refnum, this);
            return this.refnum;
        }
    }

    public static final class proxyIb implements Seq.Proxy, Ib {
        private final int refnum;

        public proxyIb(int i) {
            this.refnum = i;
            Seq.trackGoRef(i, this);
        }

        @Override
        public native void a(long j);

        @Override
        public native void b();

        @Override
        public final int incRefnum() {
            Seq.incGoRef(this.refnum, this);
            return this.refnum;
        }
    }

    static {
        Seq.touch();
        _init();
    }

    private Libdarktunnel() {
    }

    private static native void _init();

    public static native String e(long j, String str, String str2, String str3, long j2, String str4, boolean z, String str5, long j3, String str6, String str7, String str8, String str9, long j4, String str10, String str11, String str12, long j5, String str13, String str14, boolean z2, String str15, String str16);

    public static native Ca newCa(String str);

    public static native Ma newMa(Ia ia, Ib ib, long j, String str, long j2, long j3, String str2);

    public static native void r(long j, String str, String str2);

    public static void touch() {
    }
}
