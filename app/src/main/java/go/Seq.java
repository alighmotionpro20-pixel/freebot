package go;

public class Seq {
    public interface GoObject {
        int incRefnum();
    }

    public interface Proxy extends GoObject {
    }
}
