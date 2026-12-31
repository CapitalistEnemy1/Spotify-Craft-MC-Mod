import java.util.jar.JarFile;
import java.lang.classfile.ClassFile;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class PortCheck {
    public static void main(String[] args) throws Exception {
        boolean single=Path.of(args[0]).getParent().getParent().getFileName().toString().startsWith("26.4");
        String graphics="Lnet/minecraft/client/gui/GuiGraphicsExtractor;";
        String hud="("+graphics+(single?"":"Lnet/minecraft/client/DeltaTracker;")+")V";
        var expected = Map.of(
            "Minecraft",Set.of("tick()V"),
            args[0].matches("26[.][234].*")?"gui/Hud":"gui/Gui",Set.of("extractRenderState"+hud,"extractItemHotbar"+hud,"extractCrosshair"+hud),
            "gui/screens/TitleScreen",Set.of("extractRenderState("+graphics+(single?"":"IIF")+")V"),
            "renderer/LevelRenderer",Set.of("submitEntities(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/state/level/LevelRenderState;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"),
            "multiplayer/MultiPlayerGameMode",Set.of("attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V"));
        var cf=ClassFile.of();
        try(var jar = new JarFile(args[0])) {
            for(var e:expected.entrySet()) {
                String name="net/minecraft/client/"+e.getKey()+".class";
                var methods=cf.parse(jar.getInputStream(jar.getJarEntry(name)).readAllBytes()).methods();
                for(String target:e.getValue()) {
                    if(methods.stream().noneMatch(m->(m.methodName().stringValue()+m.methodType().stringValue()).equals(target)))
                        throw new AssertionError(name+" "+target);
                }
            }
        }
        if(args.length==1) { System.out.println("Verified descriptors in "+args[0]); return; }
        for(String type : new String[]{args[1],"dev.neonlyrics.port.ClientHooks","dev.neonlyrics.NeonLyrics",
                "net.anonbot.radiomod.RadioModClient","dev.neonlyrics.gui.LyricsScreen","dev.neonlyrics.sky.WorldSky",
                "dev.neonlyrics.mixin.PortWorld","dev.neonlyrics.mixin.PortHud"}) {
            var clazz=Class.forName(type,false,PortCheck.class.getClassLoader());
            clazz.getDeclaredMethods();
            clazz.getDeclaredConstructors();
        }
        System.out.println("Port linkage and Minecraft hook targets checked for "+args[1]);
    }
}
