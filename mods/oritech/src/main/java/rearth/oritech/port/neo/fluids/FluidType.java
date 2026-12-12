package rearth.oritech.port.neo.fluids;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Свойства жидкости, как FluidType NeoForge: плотность, температура, вязкость, свет и поведение сущностей в ней.
 * Типы своих жидкостей Oritech регистрирует через {@link #register}, жидкость с типом связывает {@link #bind}.
 * Для чужих жидкостей тип строится по атрибутам Fabric ({@link FluidVariantAttributes}).
 */
public class FluidType {
    public static final int BUCKET_VOLUME = 1000;

    private static final Map<Identifier, FluidType> BY_ID = new ConcurrentHashMap<>();
    private static final Map<Fluid, FluidType> BY_FLUID = new ConcurrentHashMap<>();

    public static final FluidType EMPTY = new FluidType(Properties.create().descriptionId("block.minecraft.air").density(0).viscosity(0).canSwim(false).canDrown(false).canPushEntity(false));
    public static final FluidType WATER = new FluidType(Properties.create().descriptionId("block.minecraft.water").isWaterLike(true).canHydrate(true).canExtinguish(true).supportsBoating(true));
    public static final FluidType LAVA = new FluidType(Properties.create().descriptionId("block.minecraft.lava").canSwim(false).canDrown(false).lightLevel(15).density(3000).viscosity(6000).temperature(1300).motionScale(0.0023333333333333335D));

    static {
        BY_FLUID.put(Fluids.EMPTY, EMPTY);
        BY_FLUID.put(Fluids.WATER, WATER);
        BY_FLUID.put(Fluids.FLOWING_WATER, WATER);
        BY_FLUID.put(Fluids.LAVA, LAVA);
        BY_FLUID.put(Fluids.FLOWING_LAVA, LAVA);
    }

    @Nullable
    private String descriptionId;
    private final double motionScale;
    private final boolean canPushEntity;
    private final boolean canSwim;
    private final boolean canDrown;
    private final float fallDistanceModifier;
    private final boolean canExtinguish;
    private final boolean canConvertToSource;
    private final boolean supportsBoating;
    private final boolean canHydrate;
    private final boolean waterLike;
    private final int lightLevel;
    private final int density;
    private final int temperature;
    private final int viscosity;
    private final Rarity rarity;

    public FluidType(Properties properties) {
        this.descriptionId = properties.descriptionId;
        this.motionScale = properties.motionScale;
        this.canPushEntity = properties.canPushEntity;
        this.canSwim = properties.canSwim;
        this.canDrown = properties.canDrown;
        this.fallDistanceModifier = properties.fallDistanceModifier;
        this.canExtinguish = properties.canExtinguish;
        this.canConvertToSource = properties.canConvertToSource;
        this.supportsBoating = properties.supportsBoating;
        this.canHydrate = properties.canHydrate;
        this.waterLike = properties.waterLike;
        this.lightLevel = properties.lightLevel;
        this.density = properties.density;
        this.temperature = properties.temperature;
        this.viscosity = properties.viscosity;
        this.rarity = properties.rarity;
    }

    /** Регистрирует тип под id: ключ перевода по умолчанию — {@code fluid_type.<ns>.<path>}. */
    public static <T extends FluidType> T register(Identifier id, T type) {
        if (((FluidType) type).descriptionId == null) {
            ((FluidType) type).descriptionId = id.toLanguageKey("fluid_type");
        }
        BY_ID.put(id, type);
        return type;
    }

    @Nullable
    public static FluidType byId(Identifier id) {
        return BY_ID.get(id);
    }

    /** Связывает жидкость (источник и течение) с её типом. */
    public static void bind(Fluid fluid, FluidType type) {
        BY_FLUID.put(fluid, type);
    }

    /** Тип жидкости Oritech для физики сущностей; null для ванильных и чужих жидкостей — их двигает игра. */
    @Nullable
    public static FluidType forEntityPhysics(FluidState state) {
        return state.getType() instanceof BaseFlowingFluid flowing ? flowing.getFluidType() : null;
    }

    /** Тип жидкости; для чужих жидкостей — по атрибутам Fabric. */
    public static FluidType of(Fluid fluid) {
        var type = BY_FLUID.get(fluid);
        if (type != null) {
            return type;
        }
        if (fluid instanceof BaseFlowingFluid flowing) {
            return flowing.getFluidType();
        }
        return BY_FLUID.computeIfAbsent(fluid, FluidType::fromFabricAttributes);
    }

    private static FluidType fromFabricAttributes(Fluid fluid) {
        var variant = FluidVariant.of(fluid);
        var props = Properties.create()
                .lightLevel(FluidVariantAttributes.getLuminance(variant))
                .temperature(FluidVariantAttributes.getTemperature(variant))
                .viscosity(FluidVariantAttributes.getViscosity(variant, null))
                .density(FluidVariantAttributes.isLighterThanAir(variant) ? -1000 : 1000);
        return new FluidType(props) {
            @Override
            public Component getDescription() {
                return FluidVariantAttributes.getName(variant);
            }
        };
    }

    public String getDescriptionId() {
        return descriptionId == null ? "fluid_type.unknown" : descriptionId;
    }

    public String getDescriptionId(FluidStack stack) {
        return getDescriptionId();
    }

    public Component getDescription() {
        return Component.translatable(getDescriptionId());
    }

    public Component getDescription(FluidStack stack) {
        return getDescription();
    }

    public double motionScale(Entity entity) {
        return motionScale;
    }

    public boolean canPushEntity(Entity entity) {
        return canPushEntity;
    }

    public boolean canSwim(Entity entity) {
        return canSwim;
    }

    public boolean canDrownIn(LivingEntity entity) {
        return canDrown;
    }

    public float getFallDistanceModifier(Entity entity) {
        return fallDistanceModifier;
    }

    public boolean canExtinguish(Entity entity) {
        return canExtinguish;
    }

    public boolean canConvertToSource() {
        return canConvertToSource;
    }

    public boolean supportsBoating() {
        return supportsBoating;
    }

    public boolean canHydrate() {
        return canHydrate;
    }

    public boolean isWaterLike() {
        return waterLike;
    }

    public int getLightLevel() {
        return lightLevel;
    }

    public int getLightLevel(FluidStack stack) {
        return lightLevel;
    }

    public int getDensity() {
        return density;
    }

    public int getDensity(FluidStack stack) {
        return density;
    }

    public int getTemperature() {
        return temperature;
    }

    public int getTemperature(FluidStack stack) {
        return temperature;
    }

    public int getViscosity() {
        return viscosity;
    }

    public int getViscosity(FluidStack stack) {
        return viscosity;
    }

    public Rarity getRarity() {
        return rarity;
    }

    /** Своё движение сущности в жидкости; true — ванильное движение не нужно. Вызывается миксином порта. */
    public boolean move(LivingEntity entity, Vec3 movementVector, double gravity) {
        return false;
    }

    /** Своё движение выброшенного предмета в жидкости; по умолчанию как у NeoForge — плавает, как в воде. Вызывается миксином порта. */
    public void setItemMovement(ItemEntity entity) {
        var movement = entity.getDeltaMovement();
        entity.setDeltaMovement(movement.x * 0.99F, movement.y + (movement.y < 0.06F ? 5.0E-4F : 0.0F), movement.z * 0.99F);
    }

    @Override
    public String toString() {
        return "FluidType[" + getDescriptionId() + "]";
    }

    public static final class Properties {
        @Nullable
        private String descriptionId;
        private double motionScale = 0.014D;
        private boolean canPushEntity = true;
        private boolean canSwim = true;
        private boolean canDrown = true;
        private float fallDistanceModifier = 0.5F;
        private boolean canExtinguish = false;
        private boolean canConvertToSource = false;
        private boolean supportsBoating = false;
        private boolean canHydrate = false;
        private boolean waterLike = false;
        private int lightLevel = 0;
        private int density = 1000;
        private int temperature = 300;
        private int viscosity = 1000;
        private Rarity rarity = Rarity.COMMON;

        private Properties() {
        }

        public static Properties create() {
            return new Properties();
        }

        public Properties descriptionId(String descriptionId) {
            this.descriptionId = descriptionId;
            return this;
        }

        public Properties motionScale(double motionScale) {
            this.motionScale = motionScale;
            return this;
        }

        public Properties canPushEntity(boolean canPushEntity) {
            this.canPushEntity = canPushEntity;
            return this;
        }

        public Properties canSwim(boolean canSwim) {
            this.canSwim = canSwim;
            return this;
        }

        public Properties canDrown(boolean canDrown) {
            this.canDrown = canDrown;
            return this;
        }

        public Properties fallDistanceModifier(float fallDistanceModifier) {
            this.fallDistanceModifier = fallDistanceModifier;
            return this;
        }

        public Properties canExtinguish(boolean canExtinguish) {
            this.canExtinguish = canExtinguish;
            return this;
        }

        public Properties canConvertToSource(boolean canConvertToSource) {
            this.canConvertToSource = canConvertToSource;
            return this;
        }

        public Properties supportsBoating(boolean supportsBoating) {
            this.supportsBoating = supportsBoating;
            return this;
        }

        public Properties canHydrate(boolean canHydrate) {
            this.canHydrate = canHydrate;
            return this;
        }

        public Properties isWaterLike(boolean waterLike) {
            this.waterLike = waterLike;
            return this;
        }

        public Properties lightLevel(int lightLevel) {
            this.lightLevel = lightLevel;
            return this;
        }

        public Properties density(int density) {
            this.density = density;
            return this;
        }

        public Properties temperature(int temperature) {
            this.temperature = temperature;
            return this;
        }

        public Properties viscosity(int viscosity) {
            this.viscosity = viscosity;
            return this;
        }

        public Properties rarity(Rarity rarity) {
            this.rarity = rarity;
            return this;
        }
    }
}
