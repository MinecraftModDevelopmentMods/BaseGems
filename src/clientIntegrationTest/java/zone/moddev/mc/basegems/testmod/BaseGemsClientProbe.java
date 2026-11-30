package zone.moddev.mc.basegems.testmod;
import java.util.*;
import net.minecraft.block.Block;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.model.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.*;
import net.minecraftforge.fml.common.Mod;
import zone.moddev.mc.basegems.client.GemConfigScreen;
import zone.moddev.mc.basegems.config.*;
import zone.moddev.mc.basegems.content.*;
import zone.moddev.mc.orespawn.api.client.WorldSettingsExtensionRegistry;

/** Explicit automated client gate; excluded from production and manual profiles. */
@Mod("basegemsclientprobe")
@Mod.EventBusSubscriber(modid="basegemsclientprobe",value=Dist.CLIENT)
public final class BaseGemsClientProbe {
    private static int state,ticks,loaded;
    private static net.minecraft.server.MinecraftServer stopping;
    private static void require(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||state==5)return;
        Minecraft mc=Minecraft.getInstance();
        try{
            if(ticks%200==0)System.out.println("BASEGEMS_CLIENT_STAGE "+state+" screen="+(mc.screen==null?"null":mc.screen.getClass().getName()));
            if(mc.screen instanceof net.minecraftforge.fml.client.gui.screen.LoadingErrorScreen){
                StringBuilder details=new StringBuilder();
                for(java.lang.reflect.Field f:mc.screen.getClass().getDeclaredFields())if(java.util.List.class.isAssignableFrom(f.getType())){
                    f.setAccessible(true);for(Object message:(java.util.List<?>)f.get(mc.screen)){
                        if(message instanceof net.minecraftforge.fml.ModLoadingWarning)details.append(((net.minecraftforge.fml.ModLoadingWarning)message).formatToString());
                        else details.append(message);
                    }
                }
                throw new IllegalStateException("Forge loading screen: "+details);
            }
            if(++ticks>3600)throw new IllegalStateException("Client gate timeout in stage "+state);
            if(state==0&&mc.screen instanceof MainMenuScreen){
                validate(mc);
                createWorld(mc);state=1;ticks=0;
            }else if(state==1&&mc.level!=null&&mc.player!=null&&++loaded>80){
                validateWorldRendering(mc);
                stopping=mc.getSingleplayerServer();mc.level.disconnect();mc.setLevel(null);mc.setScreen(new MainMenuScreen());state=2;ticks=0;loaded=0;
            }else if(state==2&&mc.screen instanceof MainMenuScreen&&!stopping.getRunningThread().isAlive()){
                mc.loadLevel("basegems-smoke");state=3;ticks=0;
            }else if(state==3&&mc.level!=null&&mc.player!=null&&++loaded>80){
                stopping=mc.getSingleplayerServer();mc.level.disconnect();mc.setLevel(null);mc.setScreen(new MainMenuScreen());state=4;ticks=0;
            }else if(state==4&&!stopping.getRunningThread().isAlive()){
                Files.write(Paths.get("client-probe.json"),("{\"status\":\"passed\",\"items\":"+ModContent.items().size()+",\"ores\":33,\"worldReopened\":true}").getBytes(java.nio.charset.StandardCharsets.UTF_8));state=5;mc.stop();
            }
        }catch(Throwable e){
            e.printStackTrace();try{Files.write(Paths.get("client-probe.json"),("{\"status\":\"failed\",\"failure\":\""+e.toString().replace("\"","'")+"\"}").getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(Exception ignored){}state=5;mc.stop();
        }
    }
    private static void createWorld(Minecraft mc) {
        net.minecraft.util.registry.DynamicRegistries.Impl registries = net.minecraft.util.registry.DynamicRegistries.builtin();
        java.util.Properties properties = new java.util.Properties();
        properties.setProperty("level-seed", "24112026");
        net.minecraft.world.gen.settings.DimensionGeneratorSettings generator =
                net.minecraft.world.gen.settings.DimensionGeneratorSettings.create(registries, properties);
        mc.createLevel("basegems-smoke", new WorldSettings("Base Gems 1.16 smoke", GameType.CREATIVE, false,
                net.minecraft.world.Difficulty.NORMAL, true, new net.minecraft.world.GameRules(),
                net.minecraft.util.datafix.codec.DatapackCodec.DEFAULT), registries, generator);
    }

    private static void validateWorldRendering(Minecraft mc) {
        for (net.minecraft.entity.EntityType<zone.moddev.mc.basegems.entity.MaterialProjectile> type :
                Arrays.asList(zone.moddev.mc.basegems.entity.ModEntities.CUSTOM_ARROW.get(),
                        zone.moddev.mc.basegems.entity.ModEntities.CUSTOM_BOLT.get())) {
            zone.moddev.mc.basegems.entity.MaterialProjectile projectile = type.create(mc.level);
            require(projectile != null && mc.getEntityRenderDispatcher().getRenderer(projectile)
                    instanceof zone.moddev.mc.basegems.client.MaterialProjectileRenderer,
                    "Native projectile renderer " + type.getRegistryName());
        }
        ModContent.blocks().forEach((name, block) -> {
            if (block instanceof net.minecraft.block.DoorBlock || block instanceof net.minecraft.block.TrapDoorBlock
                    || block instanceof net.minecraft.block.PaneBlock) {
                require(net.minecraft.client.renderer.RenderTypeLookup.canRenderInLayer(block.defaultBlockState(),
                        net.minecraft.client.renderer.RenderType.cutoutMipped()), "Decorative cutout " + name);
            }
        });
        validateItemProperties(mc);
        for (FluidContent fluid : ModContent.fluids().values()) {
            require(net.minecraft.client.renderer.RenderTypeLookup.canRenderInLayer(fluid.source().get().defaultFluidState(),
                    net.minecraft.client.renderer.RenderType.translucent()), "Source fluid render layer");
            require(net.minecraft.client.renderer.RenderTypeLookup.canRenderInLayer(fluid.flowing().get().defaultFluidState(),
                    net.minecraft.client.renderer.RenderType.translucent()), "Flowing fluid render layer");
            require(net.minecraft.client.renderer.RenderTypeLookup.canRenderInLayer(fluid.block().get().defaultBlockState(),
                    net.minecraft.client.renderer.RenderType.translucent()), "Fluid block render layer");
        }
    }
    private static void validateItemProperties(Minecraft mc) {
        net.minecraft.entity.player.ServerPlayerEntity player = net.minecraftforge.common.util.FakePlayerFactory
                .getMinecraft(mc.getSingleplayerServer().overworld());
        int checked = 0;
        for (net.minecraft.item.Item item : ModContent.items().values()) {
            String[] keys = item instanceof net.minecraft.item.BowItem ? new String[]{"pull", "pulling"}
                    : item instanceof net.minecraft.item.ShieldItem ? new String[]{"blocking"}
                    : item instanceof net.minecraft.item.FishingRodItem ? new String[]{"cast"} : new String[0];
            ItemStack stack = new ItemStack(item);
            player.setItemInHand(net.minecraft.util.Hand.MAIN_HAND, stack);
            for (String key : keys) {
                net.minecraft.item.IItemPropertyGetter property = net.minecraft.item.ItemModelsProperties.getProperty(item, new ResourceLocation(key));
                require(property != null, "Missing item model property " + item.getRegistryName() + ":" + key);
                require(property.call(stack, mc.level, null) == 0, "Inactive item property " + key);
                if (key.equals("cast")) {
                    player.fishing = new net.minecraft.entity.projectile.FishingBobberEntity(player, player.getLevel(), 0, 0);
                    require(property.call(stack, mc.level, player) == 1, "Cast rod model");
                    validateActiveItemModel(mc, stack, player);
                    player.fishing = null;
                } else {
                    player.startUsingItem(net.minecraft.util.Hand.MAIN_HAND);
                    if (!key.equals("pull")) {
                        require(property.call(stack, mc.level, player) == 1, "Active item model property " + key);
                        validateActiveItemModel(mc, stack, player);
                    }
                    player.stopUsingItem();
                }
                checked++;
            }
        }
        player.setItemInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
        require(checked == 198, "All gem item model properties: " + checked);
        try { Files.write(Paths.get("item-properties.json"), ("{\"status\":\"passed\",\"properties\":" + checked + "}").getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
        catch (java.io.IOException failure) { throw new RuntimeException(failure); }
    }

    private static void validateActiveItemModel(Minecraft mc, ItemStack stack, net.minecraft.entity.LivingEntity user) {
        IBakedModel standby = mc.getItemRenderer().getItemModelShaper().getItemModel(stack);
        IBakedModel active = mc.getItemRenderer().getModel(stack, mc.level, user);
        require(active != standby && active != mc.getModelManager().getMissingModel(),
                "Active model override " + stack.getItem().getRegistryName());
    }

    private static void validate(Minecraft mc){
        try { CutoutOcclusionChecks.run(); } catch (Exception failure) { throw new RuntimeException(failure); }
        Screen parent=mc.screen;
        Screen config=ModList.get().getModContainerById("basegems").get().getCustomExtension(ExtensionPoint.CONFIGGUIFACTORY).get().apply(mc,parent);
        require(config instanceof GemConfigScreen,"Mods-list config factory");
        String original=GemConfig.configuredMode();
        mc.setScreen(config);List<Button> buttons=new ArrayList<>();for(Object c:config.children())if(c instanceof Button)buttons.add((Button)c);
        require(buttons.size()>6,"Paged gem controls");
        buttons.get(0).onPress();
        buttons=new ArrayList<>();for(Object c:config.children())if(c instanceof Button)buttons.add((Button)c);
        buttons.get(buttons.size()-1).onPress();
        require(mc.screen==parent,"Cancel returns to parent");require(original.equals(GemConfig.configuredMode()),"Cancel preserves config");
        Screen child=WorldSettingsExtensionRegistry.extensions().stream().filter(e->"basegems:configuration".equals(e.id().toString())).findFirst().get().createScreen(parent);
        require(child instanceof GemConfigScreen,"OreSpawn child config");mc.setScreen(child);child.onClose();require(mc.screen==parent,"Child closes to parent");
        int ores=0;
        for(Map.Entry<String,net.minecraft.block.Block> e:ModContent.blocks().entrySet())if(e.getKey().endsWith("_ore")){
            ores++;net.minecraft.block.Block block=e.getValue();String name=e.getKey();
            require(net.minecraft.client.renderer.RenderTypeLookup.canRenderInLayer(block.defaultBlockState(),
                    net.minecraft.client.renderer.RenderType.cutoutMipped()),"Ore cutout "+name);
            validateOreModel(mc.getBlockRenderer().getBlockModel(block.defaultBlockState()),block,name,"minecraft:block/stone","basegems:blocks/ore_overlays/"+name);
            validateOreModel(mc.getItemRenderer().getModel(new ItemStack(block),null,null),null,name,"minecraft:block/stone","basegems:blocks/ore_overlays/"+name);
        }
        require(ores==33,"All ore overlays");
        for(String name:ModContent.items().keySet()){
            ItemStack item=new ItemStack(ModContent.item(name));IBakedModel model=mc.getItemRenderer().getModel(item,null,null);
            require(model!=mc.getModelManager().getMissingModel(),"Item model "+name);require(!item.getDisplayName().getString().startsWith("item.basegems."),"Item translation "+name);
        }
        for(String name:ModContent.fluids().keySet())validateBucketModel(mc,name+"_bucket");
    }
    private static void validateOreModel(IBakedModel model, Block block, String name, String host, String overlay) {
        require(host.equals(model.getParticleIcon().getName().toString()), name + " particle host");
        Random random = new Random(42L);
        require(model.getQuads(block == null ? null : block.defaultBlockState(), null, random).isEmpty(),
                name + " has unexpected unculled faces");

        for (Direction side : Direction.values()) {
            List<BakedQuad> quads = model.getQuads(block == null ? null : block.defaultBlockState(), side, random);
            require(quads.size() == 2, name + " should have base and overlay on " + side);
            boolean hasBase = false;
            boolean hasOverlay = false;
            for (BakedQuad quad : quads) {
                String texture = quad.getSprite().getName().toString();
                hasBase |= host.equals(texture);
                hasOverlay |= overlay.equals(texture);
                require(!"missingno".equals(quad.getSprite().getName().getPath()), name + " missing texture");
                validateOreVertices(quad, overlay.equals(texture), name);
                if (overlay.equals(texture)) {
                    boolean transparent = false;
                    boolean visible = false;

                    for (int y = 0; y < quad.getSprite().getHeight(); y++) {
                        for (int x = 0; x < quad.getSprite().getWidth(); x++) {
                            if (quad.getSprite().isTransparent(0, x, y)) transparent = true;
                            else visible = true;
                        }
                    }

                    require(transparent && visible, name + " overlay must contain ore and transparent host pixels");
                }
            }

            require(hasBase && hasOverlay, name + " lost a texture layer on " + side);
        }
    }

    private static void validateOreVertices(BakedQuad quad, boolean overlay, String name) {
        int[] vertices = quad.getVertices();
        int stride = vertices.length / 4;
        float low = overlay ? -0.05F / 16 : 0;
        float high = overlay ? 16.05F / 16 : 1;

        for (int vertex = 0; vertex < 4; vertex++) {
            net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = quad.getSprite();
            float u = (Float.intBitsToFloat(vertices[vertex * stride + 4]) - sprite.getU0())
                    * 16 / (sprite.getU1() - sprite.getU0());
            float v = (Float.intBitsToFloat(vertices[vertex * stride + 5]) - sprite.getV0())
                    * 16 / (sprite.getV1() - sprite.getV0());
            require(u >= -0.01F && u <= 16.01F && v >= -0.01F && v <= 16.01F,
                    name + " samples outside its texture sprite");
            for (int axis = 0; axis < 3; axis++) {
                float coordinate = Float.intBitsToFloat(vertices[vertex * stride + axis]);
                require(Math.min(Math.abs(coordinate - low), Math.abs(coordinate - high)) < 0.000001F,
                        name + " incorrect " + (overlay ? "overlay" : "base") + " vertex " + coordinate + " sprite=" + quad.getSprite().getName());
            }
        }
    }

    private static void validateBucketModel(Minecraft minecraft, String name) {
        ItemStack stack = new ItemStack(ModContent.item(name));
        IBakedModel model = minecraft.getItemRenderer().getModel(stack, null, null);
        Random random = new Random(42L);
        List<BakedQuad> quads = new ArrayList<BakedQuad>(model.getQuads(null, null, random));
        for (net.minecraft.util.Direction side : net.minecraft.util.Direction.values()) {
            quads.addAll(model.getQuads(null, side, random));
        }
        require(!quads.isEmpty(), name + " has no rendered quads");
        boolean hasTintedFluidLayer = false;
        for (BakedQuad quad : quads) {
            require(!"missingno".equals(quad.getSprite().getName().getPath()),
                    name + " uses the missing-texture sprite");
            if (quad.isTinted() && quad.getTintIndex() == 1) hasTintedFluidLayer = true;
        }
        require(hasTintedFluidLayer, name + " has no tintable fluid layer");
        String fluidName = name.substring(0, name.length() - "_bucket".length());
        FluidContent fluid = ModContent.fluids().get(fluidName);
        require(fluid != null, name + " has no matching fluid content");
        require(minecraft.getItemColors().getColor(stack, 1) == ModContent.fluidColour(fluid.source().get()),
                name + " does not use its material fluid colour");
    }

}
