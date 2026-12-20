package dev.local.probe;
import java.nio.ByteBuffer;

public class DetectorTest {
    static final int ROW = 1536;
    static final ByteBuffer image = ByteBuffer.allocate(ROW * 800);
    static void paint(int begin, int end, int color) {
        for (int y = begin; y < end; y++)
            for (int x = 0; x < 360; x++) image.putInt(ROW*y + x*4, color);
    }
    static void expect(int result) {
        if (Detector.detect(image, ROW, 4) != result) throw new AssertionError(result);
    }
    public static void main(String[] args) {
        expect(0);
        paint(0, 800, 0xffffffff);
        expect(0);
        paint(340, 420, 0xff6600ff);
        expect(1);
        paint(440, 520, 0x00ccd5ff);
        expect(0);
        paint(340, 420, 0xffffffff);
        expect(2);
        System.out.println("5 synthetic frames passed");
    }
}
