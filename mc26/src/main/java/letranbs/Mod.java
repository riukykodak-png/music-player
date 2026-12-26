package letranbs;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class Mod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // mensagens "!play nome" e "!stop" ficam só no seu cliente
        ClientSendMessageEvents.ALLOW_CHAT.register(msg -> {
            if (!msg.startsWith("!play ") && !msg.equals("!stop")) return true;
            Player.command(msg);
            return false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(Player::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("letranbs", "letra"), (g, delta) -> draw(g));
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (Player.line.isEmpty()) return;
        g.centeredText(Minecraft.getInstance().font, Player.line, g.guiWidth() / 2, g.guiHeight() - 75, 0xFFFFFF55);
    }
}
