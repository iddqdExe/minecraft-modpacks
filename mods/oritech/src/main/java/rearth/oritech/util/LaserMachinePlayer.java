package rearth.oritech.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.fabricmc.fabric.api.entity.FakePlayer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.transaction.Transaction;
import rearth.oritech.api.transfer.item.SimpleInventoryStorage;

public final class LaserMachinePlayer extends FakePlayer {

    private final SimpleInventoryStorage targetInventory;

    public LaserMachinePlayer(ServerLevel level, GameProfile profile, SimpleInventoryStorage targetInventory) {
        super(level, profile);
        this.targetInventory = targetInventory;
    }

    // Порт: в Fabric нет LivingDropsEvent/LivingExperienceDropEvent. Миксины LivingEntityDropsMixin и
    // EntitySpawnAtLocationMixin собирают добычу жертвы лазера сюда, а опыт не выпадает.
    private static final Map<Entity, List<ItemStack>> CAPTURED = new IdentityHashMap<>();

    public static void startCapture(LivingEntity victim) {
        CAPTURED.put(victim, new ArrayList<>());
    }

    /** true — предмет забран в захват и в мир не выпадает. */
    public static boolean capture(Entity source, ItemStack stack) {
        var captured = CAPTURED.get(source);
        if (captured == null) return false;
        // Порт: в 26.3 добыча бывает пустой стопкой (set_count 0); ваниль её не роняет, захват её не берёт.
        if (!stack.isEmpty()) captured.add(stack.copy());
        return true;
    }

    public static void finishCapture(LivingEntity victim, LaserMachinePlayer player) {
        var drops = CAPTURED.remove(victim);
        if (drops == null) return;
        try (var transaction = Transaction.openRoot()) {
            long inserted = 0;
            for (var stack : drops) {
                if (stack.isEmpty()) continue;
                inserted += player.targetInventory.insert(ItemResource.of(stack), stack.getCount(), transaction);
            }
            if (inserted > 0) transaction.commit();
        }
        // Match block-harvesting behavior: anything that does not fit is discarded.
    }
}
