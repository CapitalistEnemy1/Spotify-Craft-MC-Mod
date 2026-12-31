package dev.neonlyrics.port;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("neonlyrics")
public final class ForgeClient {
    public ForgeClient() {
        RegisterKeyMappingsEvent.BUS.addListener(event -> ClientHooks.register(event::register));
    }
}
