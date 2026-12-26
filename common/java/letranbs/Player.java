package letranbs;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;

public class Player {
    private static CompletableFuture<Audio> loading;
    private static final TreeMap<Long, String> lyrics = new TreeMap<>();
    private static int source, buffer;
    public static String line = "";

    public static void command(String msg) {
        stop();
        if (!msg.startsWith("!play ")) return;
        String name = msg.substring(6).trim();
        Path dir = FabricLoader.getInstance().getGameDir().resolve("letranbs");
        try {
            Files.createDirectories(dir);
            readLrc(dir.resolve(name + ".lrc"));
        } catch (Exception e) {
            line = "Erro ao ler a letra";
        }
        // decodifica fora da thread do jogo para não travar
        loading = CompletableFuture.supplyAsync(() -> {
            try {
                return Audio.load(dir.resolve(name + ".mp3"));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void readLrc(Path file) throws Exception {
        if (!Files.exists(file)) return;
        Pattern p = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
        for (String text : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            Matcher m = p.matcher(text);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find()) {
                times.add(Long.parseLong(m.group(1)) * 60000 + (long) (Double.parseDouble(m.group(2)) * 1000));
                end = m.end();
            }
            for (long t : times) lyrics.put(t, text.substring(end).trim());
        }
    }

    private static void stop() {
        loading = null;
        lyrics.clear();
        line = "";
        if (source != 0) {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
            source = 0;
        }
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) { stop(); return; }
        if (loading != null && loading.isDone()) {
            try {
                Audio a = loading.join();
                buffer = AL10.alGenBuffers();
                AL10.alBufferData(buffer, a.channels() == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16,
                        a.pcm(), a.rate());
                source = AL10.alGenSources();
                AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
                AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
                AL10.alSourcePlay(source);
                loading = null;
            } catch (RuntimeException e) {
                stop();
                line = "Erro ao abrir o MP3";
            }
        }
        if (source == 0) return;
        if (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED) { stop(); return; }
        long now = (long) (AL10.alGetSourcef(source, AL11.AL_SEC_OFFSET) * 1000);
        var current = lyrics.floorEntry(now);
        line = current == null ? "" : current.getValue();
    }
}
