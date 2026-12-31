package dev.neonlyrics.port;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.neonlyrics.NeonLyrics;
import net.anonbot.radiomod.RadioModClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import java.util.function.Consumer;

public final class ClientHooks {
    public record Frame(PoseStack poseStack, LevelRenderState levelState, SubmitNodeCollector submitNodeCollector) {}
    private static final NeonLyrics music = new NeonLyrics();
    private static final RadioModClient radio = new RadioModClient();
    public static boolean ready;

    public static void register(Consumer<KeyMapping> register) {
        if (ready) return;
        music.initialize(register);
        radio.initialize(register);
        ready = true;
    }
    public static void tick(Minecraft client) {
        if (ready) {
            music.tick(client);
            radio.tick(client);
        }
    }
}
