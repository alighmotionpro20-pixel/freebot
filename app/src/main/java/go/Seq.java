package go;

public class Seq {
    public interface GoObject {
        int incRefnum();
    }

    public interface Proxy extends GoObject {
    }

    public static void touch() {
    }

    public static native void trackGoRef(int i, GoObject goObject);
}
