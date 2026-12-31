package dev.neonlyrics.port;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@Mod(value="neonlyrics", dist=Dist.CLIENT)
public final class NeoClient {
    public NeoClient(IEventBus bus) {
        bus.addListener(RegisterKeyMappingsEvent.class, event -> ClientHooks.register(event::register));
    }
}
