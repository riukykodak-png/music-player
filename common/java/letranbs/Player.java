package letranbs;

import java.io.IOException;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class Player {
    private static final String[] SOUNDS = {"harp", "bass", "basedrum", "snare", "hat", "guitar",
            "flute", "bell", "chime", "xylophone", "iron_xylophone", "cow_bell", "didgeridoo",
            "bit", "banjo", "pling"};
    private static Song song;
    private static long start;
    private static int next;
    public static String line = "";

    public static void command(String msg) {
        stop();
        if (!msg.startsWith("!play ")) return;
        String name = msg.substring(6).trim();
        Path dir = FabricLoader.getInstance().getGameDir().resolve("letranbs");
        try {
            Files.createDirectories(dir);
            song = Song.load(dir.resolve(name + ".nbs"), dir.resolve(name + ".lrc"));
            start = System.currentTimeMillis();
        } catch (IOException | RuntimeException e) {
            line = "Erro ao abrir " + name;
        }
    }

    private static void stop() {
        song = null;
        next = 0;
        line = "";
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) { stop(); return; }
        if (song == null) return;
        long now = System.currentTimeMillis() - start;
        while (next < song.notes.size() && song.notes.get(next).ms() <= now) {
            Song.Note n = song.notes.get(next++);
            if (n.instrument() >= SOUNDS.length) continue; // instrumentos customizados
            SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(
                    "minecraft", "block.note_block." + SOUNDS[n.instrument()]));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, n.pitch(), n.volume()));
        }
        var current = song.lyrics.floorEntry(now);
        line = current == null ? "" : current.getValue();
        long last = song.notes.isEmpty() ? 0 : song.notes.get(song.notes.size() - 1).ms();
        if (!song.lyrics.isEmpty()) last = Math.max(last, song.lyrics.lastKey());
        if (now > last + 4000) stop();
    }
}
