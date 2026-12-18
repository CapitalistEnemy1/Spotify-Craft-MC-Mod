package dev.neonlyrics.gui;

import java.awt.Component;
import java.awt.EventQueue;
import java.awt.FileDialog;
import java.awt.Frame;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import javax.swing.JOptionPane;

public final class DesktopPicker {
   public static void main(String[] var0) throws Exception {
      boolean var1 = var0[0].equals("save");
      EventQueue.invokeAndWait(() -> {
         FileDialog var1x = new FileDialog((Frame)null, var1 ? "Export SpotifyCraft settings" : "Import SpotifyCraft settings", var1 ? 1 : 0);

         try {
            var1x.setFile(var1 ? "SpotifyCraft-settings.json" : "*.json");
            var1x.setAlwaysOnTop(true);
            var1x.setVisible(true);
            if (var1x.getFile() != null) {
               Path var2 = Path.of(var1x.getDirectory(), var1x.getFile());
               if (var1 && !var2.toString().toLowerCase(Locale.ROOT).endsWith(".json")) {
                  var2 = Path.of(String.valueOf(var2) + ".json");
                  if (Files.exists(var2, new LinkOption[0]) && JOptionPane.showConfirmDialog((Component)null, "Replace the existing JSON file?", "SpotifyCraft", 0) != 0) {
                     return;
                  }
               }

               System.out.writeBytes(var2.toString().getBytes(StandardCharsets.UTF_8));
               System.out.flush();
               return;
            }
         } finally {
            var1x.dispose();
         }

      });
   }
}
