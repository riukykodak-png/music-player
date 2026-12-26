package letranbs;

import java.io.*;
import java.nio.file.*;
import javazoom.jl.decoder.*;

record Audio(short[] pcm, int rate, int channels) {
    static Audio load(Path file) throws Exception {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            Bitstream stream = new Bitstream(in);
            Decoder decoder = new Decoder();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            int rate = 0, channels = 0;
            for (Header h = stream.readFrame(); h != null; h = stream.readFrame()) {
                SampleBuffer out = (SampleBuffer) decoder.decodeFrame(h, stream);
                rate = out.getSampleFrequency();
                channels = out.getChannelCount();
                for (int i = 0; i < out.getBufferLength(); i++) {
                    short s = out.getBuffer()[i];
                    bytes.write(s);
                    bytes.write(s >> 8);
                }
                stream.closeFrame();
                if (bytes.size() > 150_000_000) throw new IOException("MP3 muito longo");
            }
            byte[] data = bytes.toByteArray();
            short[] pcm = new short[data.length / 2];
            java.nio.ByteBuffer.wrap(data).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
            return new Audio(pcm, rate, channels);
        }
    }
}
