package dev.neonlyrics.gui;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Storage;
import dev.neonlyrics.cosmetic.Accessories;
import dev.neonlyrics.hud.Island;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;

public final class CapeLibrary {
    public static final String[] CAPES={"Equalizer","Eclipse","Royal","Custom 1","Custom 2","Custom 3"};
    public static final String[] WINGS={"Feather","Dragon","Crystal","Butterfly"};
    private static final Identifier[] ids=new Identifier[3];
    private static final boolean[] attempted=new boolean[3];
    private static boolean busy;
    private static String message="PNG image or Minecraft cape";
    private static Path file(int slot) { return Storage.dir().resolve("cape-"+(slot+1)+".png"); }

    public static Identifier texture(int slot) {
        if(!attempted[slot]) {
            attempted[slot]=true;
            if(Files.isRegularFile(file(slot))) load(slot,false);
        }
        return ids[slot];
    }

    static void rows(LyricsScreen ui) {
        var c=NeonLyrics.cfg();
        ui.pickerRow("capeType","Cape design",null,CAPES[c.capeDesign],-1,()->selectCape(-1),()->selectCape(1));
        int slot=Math.max(0,c.capeDesign-3);
        ui.linkRow("Import PNG to Custom "+(slot+1),message,()->load(slot,true));
        ui.pickerRow("wingType","Wing design",null,WINGS[c.wingDesign],-1,()->selectWings(-1),()->selectWings(1));
    }

    private static void selectCape(int delta) {
        var c=NeonLyrics.cfg();
        c.backStyle=1;
        c.capeDesign=Math.floorMod(c.capeDesign+delta,CAPES.length);
        message=c.capeDesign>=3 && !Files.exists(file(c.capeDesign-3))?"Empty slot. Choose a PNG.":"PNG image or Minecraft cape";
    }
    private static void selectWings(int delta) {
        var c=NeonLyrics.cfg();
        c.backStyle=2;
        c.wingDesign=Math.floorMod(c.wingDesign+delta,WINGS.length);
    }

    private static void load(int slot,boolean pick) {
        if(pick && busy) return;
        if(pick) { busy=true; message="Choose a PNG..."; }
        CompletableFuture.supplyAsync(()->{
            try {
                Path path=file(slot);
                if(!pick) return CapeImage.read(path);
                String name;
                try(MemoryStack stack=MemoryStack.stackPush()) {
                    name=TinyFileDialogs.tinyfd_openFileDialog("Choose cape PNG","",stack.pointers(stack.UTF8("*.png")),"PNG cape",false);
                }
                if(name==null || name.isBlank()) return null;
                byte[] data=CapeImage.read(Path.of(name));
                if(Files.exists(path) && TinyFileDialogs.tinyfd_messageBox("SpotifyCraft","Replace Custom "+(slot+1)+"?","yesno","question",0)!=1) return null;
                Files.createDirectories(path.getParent());
                Path temp=Files.createTempFile(path.getParent(),"cape-",".tmp");
                try {
                    Files.write(temp,data);
                    Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);
                } finally { Files.deleteIfExists(temp); }
                return data;
            } catch(Exception ex) { throw new IllegalArgumentException(ex); }
        }).whenComplete((data,error)->Minecraft.getInstance().execute(()->{
            if(pick) busy=false;
            if(error!=null) { message="Use a PNG up to 2048 px and 8 MiB"; Island.notify(message,false); return; }
            if(data==null) { message="Import cancelled"; return; }
            try {
                Identifier id=Identifier.fromNamespaceAndPath("neonlyrics","cosmetic/custom_cape_"+slot);
                Accessories.uploadCape(id,data);
                ids[slot]=id;
                attempted[slot]=true;
                if(pick) {
                    var c=NeonLyrics.cfg();
                    c.backStyle=1;
                    c.capeDesign=slot+3;
                    NeonLyrics.saveConfig();
                    message="Saved locally to Custom "+(slot+1);
                    Island.notify(message,true);
                }
            } catch(Exception ex) { message="Could not display cape"; Island.notify(message,false); }
        }));
    }
}
