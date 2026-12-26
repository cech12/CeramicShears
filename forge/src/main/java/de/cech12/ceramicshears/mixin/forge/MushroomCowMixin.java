package de.cech12.ceramicshears.mixin.forge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

/**
 * Workaround for a bug of Forge 62.0.x - 64.x (Minecraft 26.1.x): sheared mooshrooms drop the shears instead of the
 * mushrooms, because MushroomCow#shearInternal (added by Forge) collects the tool instead of the drop. It is fixed in
 * Forge 65.0.1 for Minecraft 26.2.
 */
@Mixin(MushroomCow.class)
public class MushroomCowMixin {

    /**
     * Collects the drop. The target is the lambda of shearInternal that gets every drop of the loot table. Not required,
     * so the game also starts if a later Forge version changes it.
     */
    @Inject(at = @At("HEAD"), method = "lambda$shearInternal$2(Ljava/util/ArrayList;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V", cancellable = true, require = 0, remap = false)
    private static void ceramicshears$collectDropInsteadOfTool(ArrayList<ItemStack> drops, ItemStack tool, ServerLevel level, ItemStack drop, CallbackInfo ci) {
        drops.add(drop);
        ci.cancel();
    }

}
