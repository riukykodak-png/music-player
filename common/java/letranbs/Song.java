package letranbs;

import java.io.*;
import java.nio.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class Song {
    public record Note(long ms, int instrument, float pitch, float volume) {}
    public final List<Note> notes = new ArrayList<>();
    public final TreeMap<Long, String> lyrics = new TreeMap<>();

    public static Song load(Path nbs, Path lrc) throws IOException {
        Song s = new Song();
        s.readNbs(ByteBuffer.wrap(Files.readAllBytes(nbs)).order(ByteOrder.LITTLE_ENDIAN));
        if (Files.exists(lrc)) s.readLrc(Files.readAllLines(lrc, StandardCharsets.UTF_8));
        return s;
    }

    private static String str(ByteBuffer b) {
        byte[] d = new byte[b.getInt()];
        b.get(d);
        return new String(d, Charset.forName("windows-1252"));
    }

    private void readNbs(ByteBuffer b) {
        int version = 0;
        int first = b.getShort();
        if (first == 0) {
            version = b.get();
            b.get(); // quantidade de instrumentos
            if (version >= 3) b.getShort();
        }
        int layers = b.getShort();
        str(b); str(b); str(b); str(b);
        double ticksPerSecond = b.getShort() / 100.0;
        b.get(); b.get(); b.get();
        for (int i = 0; i < 5; i++) b.getInt();
        str(b);
        if (version >= 4) { b.get(); b.get(); b.getShort(); }

        record Raw(int tick, int layer, int inst, int key, int vel, int fine) {}
        List<Raw> raw = new ArrayList<>();
        int tick = -1;
        for (int jump = b.getShort(); jump != 0; jump = b.getShort()) {
            tick += jump;
            int layer = -1;
            for (int lj = b.getShort(); lj != 0; lj = b.getShort()) {
                layer += lj;
                int inst = b.get() & 255, key = b.get(), vel = 100, fine = 0;
                if (version >= 4) { vel = b.get(); b.get(); fine = b.getShort(); }
                raw.add(new Raw(tick, layer, inst, key, vel, fine));
            }
        }
        int[] volume = new int[Math.max(layers, 0)];
        Arrays.fill(volume, 100);
        try {
            for (int i = 0; i < volume.length; i++) {
                str(b);
                if (version >= 4) b.get();
                volume[i] = b.get();
                if (version >= 2) b.get();
            }
        } catch (BufferUnderflowException ignored) {} // dados de camada são opcionais

        for (Raw r : raw) {
            float pitch = (float) Math.pow(2, (r.key() + r.fine() / 100.0 - 45) / 12.0);
            float vol = r.vel() / 100f * (r.layer() < volume.length ? volume[r.layer()] / 100f : 1f);
            notes.add(new Note((long) (r.tick() * 1000 / ticksPerSecond), r.inst(),
                    Math.max(0.5f, Math.min(2f, pitch)), vol));
        }
    }

    private void readLrc(List<String> lines) {
        Pattern p = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
        for (String line : lines) {
            Matcher m = p.matcher(line);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find()) {
                times.add(Long.parseLong(m.group(1)) * 60000 + (long) (Double.parseDouble(m.group(2)) * 1000));
                end = m.end();
            }
            for (long t : times) lyrics.put(t, line.substring(end).trim());
        }
    }
}
