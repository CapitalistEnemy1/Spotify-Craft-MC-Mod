"""Build the two client-only 26.x ports from the same Java sources as Fabric."""
from pathlib import Path
import concurrent.futures, hashlib, json, os, re, subprocess, sys, urllib.request, zipfile

mc=sys.argv[1] if len(sys.argv)>1 else '26.1.2'
project=Path(mc)
newhud=mc in ('26.2','26.3','26.4','26.4.1')
single=mc in ('26.4','26.4.1')
build = project/'build/ports'
libs = build/'libs'
libs.mkdir(parents=True, exist_ok=True)
deps = json.loads(Path('ports/dependencies.json').read_text()) if mc=='26.1.2' else json.loads(Path('ports/versions.json').read_text())[mc]

def verify_file(name):
    url, digest = deps[name]
    p = libs/name
    if not p.exists() or hashlib.sha256(p.read_bytes()).hexdigest()!=digest:
        with urllib.request.urlopen(url,timeout=100) as r:
            data=r.read()
        if hashlib.sha256(data).hexdigest()!=digest: raise ValueError(name)
        p.write_bytes(data)

def adapt(p):
    s=p.read_text(encoding='utf8')
    if p.stem=='PortHooks' and newhud:
        s=s.replace('gui.Gui;', 'gui.Hud;').replace('@Mixin(Gui.class)','@Mixin(Hud.class)')
        if single:
            s=s.replace(',DeltaTracker dt','').replace('(g,dt)','(g,g.deltaTracker())').replace(',int x,int y,float delta','')
        return s
    if single:
        s=s.replace('RenderType.create("neonlyrics_panel", RenderSetup.nonOitBuilder(Bridge.quads()).createRenderSetup())','net.minecraft.client.renderer.rendertype.RenderTypes.debugQuads()')
        s=re.sub(r'(\b(?:this\.\w+|var0))\.visible = ([^;]+);',r'\1.setVisible(\2);',s)
        s=s.replace('this.idBox.visible','this.idBox.isVisible()')
        s=re.sub(r'Bridge.left\((this.minecraft|Minecraft.getInstance\(\)).mouseHandler.activeButton\)',r'(org.lwjgl.glfw.GLFW.glfwGetMouseButton(\1.getWindow().handle(),0)==1)',s)
        for axis in 'xy':
            s=re.sub(r'var12.mouseHandler\.'+axis+'pos [^;]+;', 'var12.mouseHandler.getScaled'+axis.upper()+'Pos(var13);',s)
    if p.stem=='SettingsIO' and 'ModContainer' in s:
        s=re.sub(r'Path var1 = .*FabricLoader.*getFirst\(\);',"""Path var1 = java.nio.file.Files.createTempDirectory("spotifycraft-picker");
      var1.toFile().deleteOnExit();
      Path helper=var1.resolve("dev/neonlyrics/gui/DesktopPicker.class");
      Path dir=helper.getParent();
      java.nio.file.Files.createDirectories(dir);
      for(String sub : new String[]{"dev","dev/neonlyrics","dev/neonlyrics/gui"}) var1.resolve(sub).toFile().deleteOnExit();
      helper.toFile().deleteOnExit();
      try(var in=DesktopPicker.class.getResourceAsStream("DesktopPicker.class")) {
         java.nio.file.Files.copy(in,helper);
      }""",s)
    if not any(t in s for t in ['net.fabricmc','RenderType.create']): return s
    s=re.sub(r'^import net.fabricmc.*;\n','',s,flags=re.M)
    s=s.replace(' implements ClientModInitializer','')
    s=s.replace('FabricLoader.getInstance().getConfigDir()', 'java.nio.file.Path.of("config")')
    s=s.replace('KeyMappingHelper.getBoundKeyOf(NeonLyrics.keyMenu)', 'com.mojang.blaze3d.platform.InputConstants.getKey(NeonLyrics.keyMenu.saveString())')
    s=s.replace('LevelSubmitContext','LevelRenderContext')
    s=s.replace('LevelRenderContext','dev.neonlyrics.port.ClientHooks.Frame')
    s=s.replace('RenderType.create("neonlyrics_panel", RenderSetup.builder(RenderPipelines.DEBUG_QUADS).createRenderSetup())','net.minecraft.client.renderer.rendertype.RenderTypes.debugQuads()')
    s=s.replace('void onInitializeClient()', 'void initialize(java.util.function.Consumer<net.minecraft.client.KeyMapping> register)')
    if p.stem=='NeonLyrics':
        s=re.sub(r'(\w+) = KeyMappingHelper.registerKeyMapping\((new KeyMapping\(.*\))\);',r'\1 = \2; register.accept(\1);',s)
        s=s[:s.index('      HudElementRegistry.addFirst')]+'      SpotifyClient.init();\n   }\n\n   public void tick'+s.split('   private void tick',1)[1]
    if p.stem=='RadioModClient':
        a=s.index('      ClientTickEvents.END_CLIENT_TICK')
        b=s.index('         while(toggleRadioKey',a)
        s=s[:a]+'      register.accept(toggleRadioKey);\n   }\n\n   public void tick(net.minecraft.client.Minecraft client) {\n      var var1=client;\n'+s[b:].replace('      });\n   }\n\n   public void playStation','   }\n\n   public void playStation',1)
    if p.stem in ('Crosshair','GlassHotbar'):
        a=s.index('   public static HudElement wrap')
        if single:
            body=s.split('private static void drawWrapped(')[1].split('{',1)[1].split('} else {')[0]
            s=s[:a]+'   public static boolean replace(GuiGraphicsExtractor g) {'+body+'return true;\n      }\n      return false;\n   }\n'+s[s.index('   private static void ',a):s.index('   // $FF: synthetic method',a)]+'}\n'
            return s
        b=s.index('         ',s.index('return (g, delta) -> {',a)+len('return (g, delta) -> {'))
        c=s.index('         } else {',b)
        s=s[:a]+'   public static boolean replace(net.minecraft.client.gui.GuiGraphicsExtractor g) {\n'+s[b:c]+'            return true;\n         }\n         return false;\n   }\n\n'+s[s.index('   private static void ',c):]
    if p.stem=='StartupIntro':
        if single:
            return s[:s.index('   public static void register()')]+'   public static void draw(GuiGraphicsExtractor g) {\n      if(done || !NeonLyrics.cfg().fxStartup) return;\n      if(start<0) start=System.currentTimeMillis();\n      '+s[s.index('if (!done) {'):s.index('   private static void adapt5')]+'}\n'
        s=s[:s.index('   public static void register()')]+'''   public static void draw(net.minecraft.client.gui.GuiGraphicsExtractor g) {
      if(done || !NeonLyrics.cfg().fxStartup) return;
      if(start<0) start=System.currentTimeMillis();
'''+s[s.index('               if (!done) {'):s.index('            });')]+'   }\n}\n'
    return s

def compile_port(loader):
    out=build/loader
    src=out/'java'
    classes=out/'classes'
    classes.mkdir(exist_ok=True,parents=True)
    files=[]
    for p in (project/'src/main/java').rglob('*.java'):
        if p.name=='RadioModMenuApi.java': continue
        f=src/p.relative_to(project/'src/main/java')
        f.parent.mkdir(exist_ok=True,parents=True)
        f.write_text(adapt(p),encoding='utf8')
        files.append(f)
    for d in ['shared/common','shared/modern','ports/common','ports/'+loader]:
        for p in Path(d).rglob('*.java'):
            if p.stem=='PortHooks':
                f=src/p.name
                f.write_text(adapt(p),encoding='utf8')
                files.append(f)
            else: files.append(p)
    names=['neo-universal','loader','bus','dist'] if loader=='neoforge' else ['forge-universal','javafmllanguage','fmlcore','fmlloader','eventbus']
    cp=[project/'deps/minecraft.jar',*(libs/(n+'.jar') for n in names),*sorted((project/'deps/libs').glob('*.jar')),*sorted(Path('shared/resources/META-INF/jars').glob('*.jar'))]
    args=out/'javac.args'
    args.write_text('\n'.join('"'+p.as_posix()+'"' for p in files),encoding='utf8')
    subprocess.run([str(Path(os.environ['JAVA_HOME'])/'bin/javac'),'-proc:none','--release','25','-encoding','UTF-8','-cp',os.pathsep.join(map(str,cp)),'-d',str(classes),'@'+str(args)],check=True)
    # Check the compiled classes before packing a mod.
    check=out/'checks'
    check.mkdir(exist_ok=True)
    checkcp=os.pathsep.join(map(str,[check,classes,*cp]))
    java=Path(os.environ['JAVA_HOME'])/'bin'
    subprocess.run([str(java/'javac'),'-proc:none','-cp',checkcp,'-d',str(check),'ci/PortCheck.java','ci/LibraryCheck.java'],check=True)
    subprocess.run([str(java/'java'),'-Xverify:all','-cp',checkcp,'dev.neonlyrics.lyrics.LibraryCheck'],check=True)
    main='NeoClient' if loader=='neoforge' else 'ForgeClient'
    subprocess.run([str(java/'java'),'-Xverify:all','-cp',checkcp,'PortCheck',str(cp[0]),'dev.neonlyrics.port.'+main],check=True)
    return classes

def ship(loader,classes):
    neo=loader=='neoforge'
    title='NeoForge' if neo else 'Forge'
    dest=build/f'SpotifyCraft({title})({mc}).jar'
    toml='META-INF/'+('neoforge.' if neo else '')+'mods.toml'
    config='''modLoader="javafml"
loaderVersion="[3,]"
license="MIT"
[[mods]]
modId="neonlyrics"
version="2.1.0-v14"
displayName="SpotifyCraft"
description="Desktop music, sky lyrics and radio. Client only."
displayTest="IGNORE_ALL_VERSION"
[[dependencies.neonlyrics]]
modId="minecraft"
'''+('type="required"' if neo else 'mandatory=true')+'''
versionRange="[26.1.2]"
ordering="NONE"
side="CLIENT"
'''
    config=config.replace('[26.1.2]',f'[{mc}]').replace('2.1.0-v14','2.1.8-v23')
    manifest='Manifest-Version: 1.0\r\n'
    if neo: config+='\n[[mixins]]\nconfig="neonlyrics.mixins.json"\n'
    else: manifest+='MixinConfigs: neonlyrics.mixins.json\r\n'
    resources=project/'build/resources/main'
    mix=json.loads((resources/'neonlyrics.mixins.json').read_bytes())
    mix['client']+=['PortTicks','PortWorld','PortHud','PortCombat','PortTitle']
    with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED) as z:
        z.writestr('META-INF/MANIFEST.MF',manifest+'\r\n')
        z.writestr(toml,config)
        z.writestr('neonlyrics.mixins.json',json.dumps(mix))
        for root in (classes,resources):
            for f in sorted(root.rglob('*')):
                if not f.is_file(): continue
                name=f.relative_to(root).as_posix()
                if name.startswith('META-INF/') or name in ['fabric.mod.json','neonlyrics.mixins.json','neonlyrics.accesswidener']: continue
                z.write(f,name)
        for lib in Path('shared/resources/META-INF/jars').glob('*.jar'):
            with zipfile.ZipFile(lib) as jar:
                for name in jar.namelist():
                    if name == 'fabric.mod.json' or name.endswith('/') or name in z.NameToInfo: continue
                    if name.startswith('META-INF/') and not name.startswith('META-INF/services/'):
                        if 'LICENSE' in name.upper() or 'NOTICE' in name.upper(): z.writestr('META-INF/licenses/'+lib.stem+'/'+name.split('/')[-1],jar.read(name))
                        continue
                    z.writestr(name,jar.read(name))
    with zipfile.ZipFile(dest) as z:
        assert not z.testzip() and toml in z.namelist()
        assert 'fabric.mod.json' not in z.namelist()
        for name in mix['client']: assert 'dev/neonlyrics/mixin/'+name+'.class' in z.namelist()
        for n in z.namelist():
            if n.endswith('.class'):
                assert not any(x in z.read(n) for x in [b'net/fabricmc/',b'com/terraformersmc/',b'net/minecraftforge/' if neo else b'net/neoforged/']),n
                assert not n.startswith(('net/minecraft/','com/mojang/')),n
    print('Verified',dest,flush=True)
if __name__=='__main__':
    with concurrent.futures.ThreadPoolExecutor(6) as pool: list(pool.map(verify_file,deps))
    for loader in ['forge','neoforge']: ship(loader,compile_port(loader))
