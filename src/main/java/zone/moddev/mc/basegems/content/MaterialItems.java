package zone.moddev.mc.basegems.content;



import zone.moddev.mc.basegems.BaseGems;
import zone.moddev.mc.basegems.data.Gem;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.util.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShearsItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.stats.Stats;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

public final class MaterialItems {
    private MaterialItems() {}

    public static final class Pickaxe extends PickaxeItem implements MaterialBacked {
        protected final Gem material;
        public Pickaxe(Gem material, Properties properties) {
            super(new MaterialTier(material), 1, -2.8F, properties);
            this.material = material;
        }
        @Override public Gem gem() { return material; }
    }

    public static final class Axe extends AxeItem implements MaterialBacked {
        protected final Gem material;
        public Axe(Gem material, Properties properties) {
            super(new MaterialTier(material), 4.0F + material.baseAttackDamage(),
                    material.axeAttackSpeed(), properties);
            this.material = material;
        }
        @Override public Gem gem() { return material; }
    }

    public static final class Shovel extends ShovelItem implements MaterialBacked {
        protected final Gem material;
        public Shovel(Gem material, Properties properties) {
            super(new MaterialTier(material), 1.5F, -3.0F, properties);
            this.material = material;
        }
        @Override public Gem gem() { return material; }
    }

    public static final class Hoe extends HoeItem implements MaterialBacked {
        protected final Gem material;
        public Hoe(Gem material, Properties properties) {
            super(new MaterialTier(material), 0, material.baseAttackDamage() - 3.0F, properties);
            this.material = material;
        }
        @Override public Gem gem() { return material; }
    }

    public static class Sword extends SwordItem implements MaterialBacked {
        protected final Gem material;
        public Sword(Gem material, Properties properties) {
            super(new MaterialTier(material), 3, -2.4F, properties);
            this.material = material;
        }
        @Override public Gem gem() { return material; }
    }

    public static final class Shears extends ShearsItem implements MaterialBacked {
        protected final Gem material;
        public Shears(Gem material, Properties properties) {
            super(properties.defaultDurability(material.toolDurability()));
            this.material = material;
        }
        @Override public Gem gem() { return material; }
        @Override public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return new MaterialTier(material).getRepairIngredient().test(repair) || super.isValidRepairItem(toRepair, repair);
        }
    }

    public static class Shield extends ShieldItem implements MaterialBacked {
        protected final Gem material;
        public Shield(Gem material, Properties properties) {
            super(properties.defaultDurability(material.shieldDurability()));
            this.material = material;
        }
        @Override public Gem gem() { return material; }
        @Override public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return new MaterialTier(material).getRepairIngredient().test(repair) || super.isValidRepairItem(toRepair, repair);
        }
    }

    public static class Bow extends BowItem implements MaterialBacked {
        protected final Gem material;

        public Bow(Gem material, Properties properties) {
            super(properties.defaultDurability(material.toolDurability()));
            this.material = material;
        }

        @Override public Gem gem() { return material; }

        @Override
        public AbstractArrowEntity customArrow(AbstractArrowEntity arrow) {
            // Forge calls this before applying Power, so enchantment bonuses stay unchanged.
            arrow.setBaseDamage(arrow.getBaseDamage() + material.baseAttackDamage() - 1.0D);

            return arrow;
        }

        @Override public java.util.function.Predicate<ItemStack> getSupportedHeldProjectiles() { return this::isArrow; }
        @Override public java.util.function.Predicate<ItemStack> getAllSupportedProjectiles() { return this::isArrow; }

        protected boolean isArrow(ItemStack stack) {
            if (stack.getItem() instanceof GemAmmoItem) {
                return ((GemAmmoItem) stack.getItem()).kind() == GemAmmoItem.Kind.ARROW;
            }
            return stack.getItem() instanceof ArrowItem;
        }
        @Override public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return new MaterialTier(material).getRepairIngredient().test(repair) || super.isValidRepairItem(toRepair, repair);
        }
    }

    public static final class Crossbow extends Bow {
        public Crossbow(Gem material, Properties properties) {
            super(material, properties);
        }

        protected boolean isArrow(ItemStack stack) {
            return stack.getItem() instanceof GemAmmoItem
                    && ((GemAmmoItem) stack.getItem()).kind() == GemAmmoItem.Kind.BOLT;
        }
        @Override
        public void releaseUsing(ItemStack bow, World world, LivingEntity user, int timeLeft) {
            if (!(user instanceof PlayerEntity)) return;
            PlayerEntity player = (PlayerEntity) user;
            boolean hasInfiniteAmmo = player.abilities.instabuild
                    || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, bow) > 0;
            ItemStack ammunition = player.getProjectile(bow);
            if (!isArrow(ammunition)) ammunition = ItemStack.EMPTY;
            int charge = getUseDuration(bow) - timeLeft;
            charge = ForgeEventFactory.onArrowLoose(bow, world, player, charge,
                    !ammunition.isEmpty() || hasInfiniteAmmo);
            if (charge < 0 || ammunition.isEmpty() && !hasInfiniteAmmo) return;

            if (ammunition.isEmpty()) ammunition = new ItemStack(ModContent.item(material.name() + "_bolt"));
            float power = getPowerForTime(charge);
            if (power < 0.1F) return;

            GemAmmoItem bolt = (GemAmmoItem) ammunition.getItem();
            boolean infiniteShot = player.abilities.instabuild
                    || bolt.isInfinite(ammunition, bow, player);
            if (!world.isClientSide) {
                AbstractArrowEntity projectile = customArrow(bolt.createArrow(world, ammunition, player));
                projectile.shootFromRotation(player, player.xRot, player.yRot, 0.0F,
                        power * 3.0F, 1.0F);
                if (power == 1.0F) projectile.setCritArrow(true);
                int powerLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
                if (powerLevel > 0) {
                    projectile.setBaseDamage(projectile.getBaseDamage() + powerLevel * 0.5D + 0.5D);
                }
                int punchLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, bow);
                if (punchLevel > 0) projectile.setKnockback(punchLevel);
                if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bow) > 0) {
                    projectile.setSecondsOnFire(100);
                }
                bow.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(net.minecraft.util.Hand.MAIN_HAND));
                if (infiniteShot) projectile.pickup = AbstractArrowEntity.PickupStatus.CREATIVE_ONLY;
                world.addFreshEntity(projectile);
            }
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARROW_SHOOT, SoundCategory.PLAYERS, 1.0F,
                    1.0F / (random.nextFloat() * 0.4F + 1.2F) + power * 0.5F);
            if (!infiniteShot && !player.abilities.instabuild) {
                ammunition.shrink(1);
                if (ammunition.isEmpty()) player.inventory.removeItem(ammunition);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
        }
    }

    public static final class FishingRod extends FishingRodItem implements MaterialBacked {
        protected final Gem material;
        public FishingRod(Gem material, Properties properties) {
            super(properties.defaultDurability(material.toolDurability()));
            this.material = material;
        }
        @Override public Gem gem() { return material; }
        @Override public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return new MaterialTier(material).getRepairIngredient().test(repair) || super.isValidRepairItem(toRepair, repair);
        }
    }

}
