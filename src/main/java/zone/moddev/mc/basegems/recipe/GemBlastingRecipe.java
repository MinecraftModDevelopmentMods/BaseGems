package zone.moddev.mc.basegems.recipe;

import com.google.gson.JsonObject;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.BlastingRecipe;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.JSONUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.crafting.CraftingHelper;
import zone.moddev.mc.basegems.BaseGems;
import zone.moddev.mc.basegems.config.GemConfig;

/** Furnace recipes also honour the gem switches. */
public final class GemBlastingRecipe extends BlastingRecipe {
    public static final IRecipeSerializer<GemBlastingRecipe> SERIALIZER = new Serializer();
    private static final int COOKING_TIME = 100;

    private GemBlastingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, float experience) {
        super(id, "", ingredient, result, experience, COOKING_TIME);
    }

    private boolean allowed() {
        return GemConfig.allows(getResultItem().getItem().getRegistryName().getPath());
    }

    @Override public boolean matches(IInventory inventory, World world) {
        return allowed() && super.matches(inventory, world);
    }

    @Override public ItemStack assemble(IInventory inventory) {
        return allowed() ? super.assemble(inventory) : ItemStack.EMPTY;
    }

    @Override public boolean isSpecial() { return !allowed(); }
    @Override public IRecipeSerializer<?> getSerializer() { return SERIALIZER; }

    private static final class Serializer extends net.minecraftforge.registries.ForgeRegistryEntry<IRecipeSerializer<?>> implements IRecipeSerializer<GemBlastingRecipe> {
        private Serializer() { setRegistryName(BaseGems.MOD_ID, "blasting"); }
        @Override public GemBlastingRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new GemBlastingRecipe(id, Ingredient.fromJson(json.get("ingredient")),
                    CraftingHelper.getItemStack(JSONUtils.getAsJsonObject(json, "result"), true),
                    JSONUtils.getAsFloat(json, "experience", 0.0F));
        }

        @Override public GemBlastingRecipe fromNetwork(ResourceLocation id, PacketBuffer buffer) {
            return new GemBlastingRecipe(id, Ingredient.fromNetwork(buffer), buffer.readItem(), buffer.readFloat());
        }

        @Override public void toNetwork(PacketBuffer buffer, GemBlastingRecipe recipe) {
            recipe.getIngredients().get(0).toNetwork(buffer);
            buffer.writeItem(recipe.getResultItem());
            buffer.writeFloat(recipe.getExperience());
        }

    }
}
