package probe;
import com.github.command17.hammering.Hammering;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.Blocks;
public class ServerCheck implements DedicatedServerModInitializer {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 public void onInitializeServer(){
  var origin=new BlockPos(20,200,20);
  var denied=origin.east();
  PlayerBlockBreakEvents.BEFORE.register((w,p,pos,state,be)->!pos.equals(denied));
  ServerLifecycleEvents.SERVER_STARTED.register(s->{
   try {
    var w=s.overworld();
    for(var t:List.of(Tiers.IRON,Tiers.GOLD,Tiers.DIAMOND,Tiers.NETHERITE)){
     var key=t.name().toLowerCase(Locale.ROOT)+"_hammer";
     var item=BuiltInRegistries.ITEM.get(new ResourceLocation("hammering",key));
     var stack=new ItemStack(item);
     check(item instanceof Hammering.Hammer && stack.getMaxDamage()==2*t.getUses(),key+" durability "+stack.getMaxDamage());
     check(s.getRecipeManager().byKey(new ResourceLocation("hammering",t==Tiers.NETHERITE?"smithing_netherite_hammer":key)).isPresent(),key+" recipe");
     for(var block:List.of(Blocks.STONE,Blocks.DIRT,Blocks.OAK_LOG,Blocks.HAY_BLOCK))
      check(stack.getDestroySpeed(block.defaultBlockState())>1,key+" "+block);
     check(EnchantmentHelper.getAvailableEnchantmentResults(30,stack,false).stream().anyMatch(e->e.enchantment==Hammering.AREA),key+" enchant");
    }
    check(EnchantmentHelper.getAvailableEnchantmentResults(30,new ItemStack(Items.IRON_PICKAXE),false).stream().noneMatch(e->e.enchantment==Hammering.AREA),"pickaxe");
    for(var face:Direction.values())for(int depth=1;depth<=3;depth++)
     check(Hammering.area(origin,face,depth).distinct().count()==9*depth-1,"volume");
    System.out.println("PASS tiers, recipes, enchantments and six orientations");
    var pl=new ServerPlayer(s,w,new GameProfile(UUID.randomUUID(),"HammerTest"));
    pl.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(s,new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),pl);
    pl.moveTo(20.5,200,17.5,0,20);
    var tool=new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("hammering","iron_hammer")));
    tool.enchant(Hammering.AREA,3);
    pl.setItemInHand(InteractionHand.MAIN_HAND,tool);
    var area=Hammering.area(origin,Direction.NORTH,3).toList();
    for(var pos:area)w.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
    w.setBlockAndUpdate(origin,Blocks.STONE.defaultBlockState());
    w.setBlockAndUpdate(origin.west(),Blocks.OBSIDIAN.defaultBlockState());
    pl.setShiftKeyDown(true);
    Hammering.mine(pl,origin,Blocks.STONE.defaultBlockState(),Direction.NORTH,tool);
    check(tool.getDamageValue()==0,"sneak");
    pl.setShiftKeyDown(false);
    check(pl.gameMode.destroyBlock(origin),"center");
    long mined=area.stream().filter(w::isEmptyBlock).count();
    System.out.println("MINED "+mined+" extra, durability "+tool.getDamageValue());
    check(mined==24 && tool.getDamageValue()==25 && !w.isEmptyBlock(denied)&&!w.isEmptyBlock(origin.west()),"area test");
    System.out.println("PASS survival break, hardness, sneak and protection");
   }finally{s.halt(false);}
  });
 }
}

