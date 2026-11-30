package zone.moddev.mc.basegems;

import java.util.Collections;

import net.minecraft.advancements.Advancement;
import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import zone.moddev.mc.basegems.content.CrackhammerItem;
import zone.moddev.mc.basegems.recipe.CrushingRecipe;

final class GemEvents {
    @SubscribeEvent
    public void onPlayerConnect(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.getPlayer();
        for (IRecipe recipe : player.getServer().getRecipeManager().getRecipes()) {
            ResourceLocation id = recipe.getId();
            if (!BaseGems.MOD_ID.equals(id.getNamespace()) || recipe.isSpecial()
                    || player.getRecipeBook().contains(recipe)) continue;
            Advancement advancement = player.getServer().getAdvancements().getAdvancement(
                    new ResourceLocation(BaseGems.MOD_ID, "recipes/" + id.getPath()));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                player.awardRecipes(Collections.singletonList(recipe));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBreak(BlockEvent.BreakEvent event) {
        PlayerEntity player = event.getPlayer();
        World world = player.level;
        ItemStack held = player.getMainHandItem();
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        if (world.isClientSide || player.isCreative() || !(held.getItem() instanceof CrackhammerItem)
                || !state.canHarvestBlock(world, pos, player)) return;

        IRecipe recipe = CrushingRecipe.find(world, new ItemStack(state.getBlock()));
        if (recipe == null) return;
        event.setCanceled(true);
        state.getBlock().playerWillDestroy(world, pos, state, player);
        if (!world.removeBlock(pos, false)) return;
        state.getBlock().destroy(world, pos, state);
        ItemEntity drop = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5,
                pos.getZ() + 0.5, recipe.getResultItem().copy());
        drop.setDefaultPickUpDelay();
        world.addFreshEntity(drop);
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(state.getBlock()));
        player.causeFoodExhaustion(0.005F);
        held.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(net.minecraft.util.Hand.MAIN_HAND));
    }
}
