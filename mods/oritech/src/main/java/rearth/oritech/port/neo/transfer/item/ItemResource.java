package rearth.oritech.port.neo.transfer.item;



import net.minecraft.core.HolderSet;import net.minecraft.tags.TagKey;import com.mojang.serialization.Codec;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import rearth.oritech.port.neo.transfer.resource.DataComponentHolderResource;

/** Предмет с компонентами без количества. Внутри — стопка из одного предмета, которую наружу не отдаём. */
public final class ItemResource implements DataComponentHolderResource<Item> {
    public static final ItemResource EMPTY = new ItemResource(ItemStack.EMPTY);

    public static final Codec<ItemResource> CODEC = ItemStackTemplate.CODEC.xmap(ItemResource::of,
            resource -> new ItemStackTemplate(resource.typeHolder(), 1, resource.getComponentsPatch()));
    public static final Codec<ItemResource> OPTIONAL_CODEC = ItemStack.OPTIONAL_CODEC.xmap(ItemResource::of, ItemResource::toStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemResource> STREAM_CODEC = ItemStack.STREAM_CODEC.map(ItemResource::of, ItemResource::toStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemResource> OPTIONAL_STREAM_CODEC = ItemStack.OPTIONAL_STREAM_CODEC.map(ItemResource::of, ItemResource::toStack);

    private final ItemStack inner;

    private ItemResource(ItemStack inner) {
        this.inner = inner;
    }

    public static ItemResource of(ItemStack stack) {
        return stack.isEmpty() ? EMPTY : new ItemResource(stack.copyWithCount(1));
    }

    public static ItemResource of(@Nullable ItemStackTemplate template) {
        return template == null ? EMPTY : of(template.create());
    }

    public static ItemResource of(ItemLike item) {
        return of(new ItemStack(item));
    }

    public static ItemResource of(ItemLike item, DataComponentPatch patch) {
        var stack = new ItemStack(item);
        stack.applyComponents(patch);
        return of(stack);
    }

    public static ItemResource of(Holder<Item> holder) {
        return of(new ItemStack(holder));
    }

    public static ItemResource of(Holder<Item> holder, DataComponentPatch patch) {
        return of(new ItemStack(holder, 1, patch));
    }

    @Override
    public Item value() {
        return inner.getItem();
    }

    public Item getItem() {
        return inner.getItem();
    }

    @Override
    public Holder<Item> typeHolder() {
        return inner.typeHolder();
    }

    @Override
    public boolean isEmpty() {
        return inner.isEmpty();
    }

    public boolean matches(ItemStack stack) {
        return ItemStack.isSameItemSameComponents(inner, stack);
    }

    public boolean matches(@Nullable ItemStackTemplate template) {
        return template == null ? isEmpty() : matches(template.create());
    }

    public boolean is(ItemLike item) {
        return inner.is(item.asItem());
    }

    public boolean is(TagKey<Item> tag) {
        return inner.is(tag);
    }

    public boolean is(Holder<Item> holder) {
        return inner.is(holder);
    }

    public boolean is(HolderSet<Item> holders) {
        return inner.is(holders);
    }

    public boolean test(Predicate<ItemStack> predicate) {
        return predicate.test(inner);
    }

    public boolean isComponentsPatchEmpty() {
        return inner.getComponentsPatch().isEmpty();
    }

    public ItemResource withMergedPatch(DataComponentPatch patch) {
        if (isEmpty() || patch.isEmpty()) {
            return this;
        }
        var stack = inner.copy();
        stack.applyComponents(patch);
        return new ItemResource(stack);
    }

    @Override
    public <D> ItemResource with(DataComponentType<D> type, @Nullable D data) {
        if (isEmpty()) {
            return this;
        }
        var stack = inner.copy();
        stack.set(type, data);
        return new ItemResource(stack);
    }

    public <D> ItemResource with(Supplier<? extends DataComponentType<D>> type, @Nullable D data) {
        return with(type.get(), data);
    }

    public ItemResource without(DataComponentType<?> type) {
        if (isEmpty()) {
            return this;
        }
        var stack = inner.copy();
        stack.remove(type);
        return new ItemResource(stack);
    }

    public ItemResource without(Supplier<? extends DataComponentType<?>> type) {
        return without(type.get());
    }

    @Override
    public DataComponentMap getComponents() {
        return inner.getComponents();
    }

    @Override
    public DataComponentPatch getComponentsPatch() {
        return inner.getComponentsPatch();
    }

    public ItemStack toStack(int count) {
        return inner.copyWithCount(count);
    }

    public ItemStack toStack() {
        return toStack(1);
    }

    public int getMaxStackSize() {
        return inner.getMaxStackSize();
    }

    public Component getHoverName() {
        return inner.getHoverName();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof ItemResource other && ItemStack.isSameItemSameComponents(inner, other.inner);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(inner);
    }

    @Override
    public String toString() {
        return "ItemResource[" + inner + "]";
    }
}
