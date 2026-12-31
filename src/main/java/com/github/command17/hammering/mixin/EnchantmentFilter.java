package com.github.command17.hammering.mixin;
import com.github.command17.hammering.Hammering;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.*;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EnchantmentHelper.class)
public class EnchantmentFilter {
    @Inject(method="getAvailableEnchantmentResults",at=@At("RETURN"))
    private static void filter(int power,ItemStack stack,boolean treasure,CallbackInfoReturnable<List<EnchantmentInstance>> result){
        if (!stack.is(net.minecraft.world.item.Items.BOOK) && !Hammering.AREA.canEnchant(stack))
            result.getReturnValue().removeIf(entry->entry.enchantment==Hammering.AREA);
    }
}
