package dev.local.probe;

import java.nio.ByteBuffer;

final class Detector {
    // Sample only the middle of our synthetic 360 x 800 test image.
    static int detect(ByteBuffer pixels, int row, int stride) {
        int orange = 0, cyan = 0;
        for (int y = 120; y < 680; y += 8) {
            for (int x = 100; x < 260; x += 8) {
                int i = y * row + x * stride;
                int r = pixels.get(i) & 255;
                int g = pixels.get(i + 1) & 255;
                int b = pixels.get(i + 2) & 255;
                if (r > 220 && g > 65 && g < 145 && b < 40) orange++;
                if (r < 40 && g > 165 && b > 165) cyan++;
            }
        }
        if (orange >= 60 && cyan == 0) return 1;
        if (cyan >= 60 && orange == 0) return 2;
        return 0;
    }
}
