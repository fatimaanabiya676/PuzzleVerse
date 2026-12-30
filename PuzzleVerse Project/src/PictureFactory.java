import java.util.*;

/** Draws a colourful, always-different landscape as SVG text. The Jigsaw cuts this picture into pieces. */
public final class PictureFactory {
    private PictureFactory() { }

    private static String hsl(int h, int s, int l) { return "hsl(" + (h % 360) + "," + s + "%," + l + "%)"; }

    public static String scene(long seed) {
        Random r = new Random(seed);
        int hue = r.nextInt(360);
        StringBuilder s = new StringBuilder();
        s.append("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 600 400' preserveAspectRatio='none'>");
        s.append("<defs><linearGradient id='sky' x1='0' y1='0' x2='0' y2='1'><stop offset='0' stop-color='")
                .append(hsl(hue, 70, 55)).append("'/><stop offset='1' stop-color='").append(hsl(hue + 50, 85, 80)).append("'/></linearGradient></defs>");
        s.append("<rect width='600' height='400' fill='url(#sky)'/>");
        for (int i = 0; i < 22; i++) {   // scattered clouds / stars so no two pieces look alike
            s.append("<circle cx='").append(r.nextInt(600)).append("' cy='").append(r.nextInt(220)).append("' r='").append(3 + r.nextInt(16))
                    .append("' fill='").append(hsl(hue + 180 + r.nextInt(80), 80, 85)).append("' fill-opacity='.75'/>");
        }
        s.append("<circle cx='").append(80 + r.nextInt(440)).append("' cy='").append(50 + r.nextInt(80)).append("' r='").append(34 + r.nextInt(22))
                .append("' fill='").append(hsl(45 + r.nextInt(20), 95, 62)).append("'/>");
        for (int m = 0; m < 3; m++) {    // mountains
            int x = r.nextInt(500) - 40, w = 200 + r.nextInt(240), top = 120 + r.nextInt(120);
            s.append("<polygon points='").append(x).append(",330 ").append(x + w / 2).append(',').append(top).append(' ').append(x + w)
                    .append(",330' fill='").append(hsl(hue + 200 + m * 25, 45, 35 + m * 8)).append("'/>");
        }
        s.append("<path d='M0 300 Q150 ").append(240 + r.nextInt(50)).append(" 300 300 T600 ").append(280 + r.nextInt(40))
                .append(" V400 H0Z' fill='").append(hsl(110 + r.nextInt(50), 55, 38)).append("'/>");
        s.append("<rect y='335' width='600' height='65' fill='").append(hsl(hue + 20, 60, 30)).append("'/>");
        for (int t = 0; t < 7; t++) {    // trees
            int x = 20 + r.nextInt(560), y = 270 + r.nextInt(70), size = 22 + r.nextInt(30);
            s.append("<rect x='").append(x - 3).append("' y='").append(y).append("' width='6' height='").append(size / 2).append("' fill='#5b3a29'/>");
            s.append("<polygon points='").append(x - size / 2).append(',').append(y + 4).append(' ').append(x).append(',').append(y - size)
                    .append(' ').append(x + size / 2).append(',').append(y + 4).append("' fill='").append(hsl(100 + r.nextInt(60), 60, 28 + r.nextInt(14))).append("'/>");
        }
        for (int i = 0; i < 18; i++) {   // colourful stripes and dots near the bottom
            s.append("<rect x='").append(r.nextInt(600)).append("' y='").append(340 + r.nextInt(50)).append("' width='").append(10 + r.nextInt(50))
                    .append("' height='").append(4 + r.nextInt(10)).append("' rx='3' fill='").append(hsl(r.nextInt(360), 85, 60)).append("'/>");
        }
        return s.append("</svg>").toString();
    }
}
