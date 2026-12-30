package com.dronewar;

import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(DroneWar.ID)
public class DroneWar {
    public static final String ID = "dronewar";
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final RegistryObject<EntityType<Drone>> DRONE = entity("drone", Drone::new, 2.0f, 0.8f);
    public static final RegistryObject<EntityType<AirDefense>> PVO = entity("pvo", AirDefense::new, 2.0f, 1.6f);
    public static final RegistryObject<EntityType<Shell>> SHELL = entity("shell", Shell::new, 0.3f, 0.3f);

    public static final RegistryObject<Item> SHAHED = ITEMS.register("shahed", () -> new SpawnItem(0));
    public static final RegistryObject<Item> REAPER = ITEMS.register("reaper", () -> new SpawnItem(1));
    public static final RegistryObject<Item> QUAD = ITEMS.register("quad", () -> new SpawnItem(2));
    public static final RegistryObject<Item> PVO_ITEM = ITEMS.register("pvo", () -> new SpawnItem(3));
    public static final RegistryObject<Item> TABLET = ITEMS.register("tablet", () -> new TabletItem());

    static <T extends Entity> RegistryObject<EntityType<T>> entity(String name, EntityType.EntityFactory<T> f, float w, float h) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MISC)
                .sized(w, h).clientTrackingRange(16).updateInterval(1).build(name));
    }

    public DroneWar() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::tabs);
        Net.register();
    }

    private void tabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(SHAHED); e.accept(REAPER); e.accept(QUAD); e.accept(PVO_ITEM); e.accept(TABLET);
        }
    }

    static class SpawnItem extends Item {
        private final int kind;
        SpawnItem(int kind) { super(new Item.Properties().stacksTo(16)); this.kind = kind; }

        @Override public InteractionResult useOn(UseOnContext c) {
            Level level = c.getLevel();
            Player p = c.getPlayer();
            if (!level.isClientSide && p != null) {
                Vec3 at = Vec3.atBottomCenterOf(c.getClickedPos().above());
                Entity e;
                if (kind < 3) {
                    Drone d = DRONE.get().create(level);
                    d.setup(kind, p.getUUID());
                    e = d;
                    at = at.add(0, 3, 0);
                } else e = PVO.get().create(level);
                e.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
                level.addFreshEntity(e);
                if (!p.getAbilities().instabuild) c.getItemInHand().shrink(1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    static class TabletItem extends Item {
        TabletItem() { super(new Item.Properties().stacksTo(1)); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TabletScreen.open());
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
        }
    }
}
