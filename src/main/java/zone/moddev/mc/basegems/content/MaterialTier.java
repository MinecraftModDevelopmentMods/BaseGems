package zone.moddev.mc.basegems.content;

import net.minecraft.item.Item;

import java.util.function.Supplier;

import zone.moddev.mc.basegems.data.Gem;

import net.minecraft.item.IItemTier;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ResourceLocation;

public final class MaterialTier implements IItemTier {
    private final Gem material;
    private final Supplier<Ingredient> repair;

    public MaterialTier(Gem material) {
        this.material = material;
        final net.minecraft.tags.ITag.INamedTag<Item> tag = ItemTags.createOptional(new ResourceLocation(material.repairIngredientTag()));
        this.repair = () -> Ingredient.of(tag);
    }

    public Gem material() { return material; }
    @Override public int getUses() { return material.toolDurability(); }
    @Override public float getSpeed() { return material.toolEfficiency(); }
    @Override public float getAttackDamageBonus() { return material.baseAttackDamage(); }
    @Override public int getLevel() { return material.toolLevel(); }
    @Override public int getEnchantmentValue() { return material.enchantability(); }
    @Override public Ingredient getRepairIngredient() { return repair.get(); }
}
