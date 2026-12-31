package com.github.command17.hammering;

import java.util.*;
import java.util.stream.Stream;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

public final class Hammering implements ModInitializer {
    static ResourceLocation id(String path){return new ResourceLocation("hammering",path);}
    static final TagKey<Block> MINEABLE=TagKey.create(Registries.BLOCK,id("mineable/hammer"));
    public static final class Hammer extends DiggerItem {
        Hammer(Tier tier,int damage,Properties props){
            super(damage,-2.8f,tier,MINEABLE,props.durability(tier.getUses()*2));
        }
        @Override public float getDestroySpeed(ItemStack stack,BlockState state){
            return super.getDestroySpeed(stack,state)/(depth(stack)+1f);
        }
    }
    public static final Enchantment AREA=new Enchantment(Enchantment.Rarity.UNCOMMON,EnchantmentCategory.DIGGER,new EquipmentSlot[]{EquipmentSlot.MAINHAND}){
        @Override public int getMaxLevel(){return 3;}
        @Override public int getMinCost(int level){return 1+(level-1)*10;}
        @Override public int getMaxCost(int level){return getMinCost(level)+50;}
        @Override public boolean canEnchant(ItemStack stack){return stack.getItem() instanceof Hammer;}
    };
    private static final Map<Player,BlockPos> busy=new WeakHashMap<>();
    private static final Map<Player,Target> targets=new WeakHashMap<>();
    private record Target(BlockPos pos,Direction face,ItemStack stack){}
    public static int depth(ItemStack stack){
        return stack.getItem() instanceof Hammer?Math.min(3,EnchantmentHelper.getItemEnchantmentLevel(AREA,stack)):0;
    }
    public static Stream<BlockPos> area(BlockPos pos,Direction face,int depth){
        if(depth<=0)return Stream.empty();
        int x=face.getStepX(),y=face.getStepY(),z=face.getStepZ();
        var a=pos.offset(x==0?-1:0,y==0?-1:0,z==0?-1:0);
        var b=pos.offset(x==0?1:x*(1-depth),y==0?1:y*(1-depth),z==0?1:z*(1-depth));
        return BlockPos.betweenClosedStream(a,b).map(BlockPos::immutable).filter(p->!p.equals(pos));
    }
    private static Direction face(Player p,BlockPos pos){
        if(p.pick(5,1,false) instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(pos))return hit.getDirection();
        return null;
    }
    public static Stream<BlockPos> findBlocks(ItemStack stack,Player p,BlockPos pos,Level world){
        if(depth(stack)==0)return Stream.empty();
        var side=face(p,pos);
        return side==null?Stream.empty():area(pos,side,depth(stack));
    }
    public static boolean canMineOther(ItemStack stack,BlockState origin,BlockState other){
        float hardness=other.getBlock().defaultDestroyTime();
        return hardness>=0 && hardness<=origin.getBlock().defaultDestroyTime() && other.is(MINEABLE) && stack.isCorrectToolForDrops(other);
    }
    public static void mine(ServerPlayer player,BlockPos pos,BlockState state,Direction face,ItemStack stack){
        if(player.isCreative()||player.isSpectator()||player.isShiftKeyDown()||busy.containsKey(player))return;
        var world=player.serverLevel();
        busy.put(player,pos);
        try{
            for(var p:area(pos,face,depth(stack)).toList()){
                if(stack.isEmpty() || player.getMainHandItem()!=stack)break;
                if(!world.hasChunkAt(p)||!world.mayInteract(player,p)||!world.getWorldBorder().isWithinBounds(p))continue;
                var other=world.getBlockState(p);
                if(canMineOther(stack,state,other))player.gameMode.destroyBlock(p);
            }
        }finally{busy.remove(player);}
    }
    @Override public void onInitialize(){
        Registry.register(BuiltInRegistries.ENCHANTMENT,id("hammering"),AREA);
        List<Item> tools=new ArrayList<>();
        for(var tier:List.of(Tiers.IRON,Tiers.GOLD,Tiers.DIAMOND,Tiers.NETHERITE)){
            var props=new Item.Properties();
            if(tier==Tiers.NETHERITE)props.fireResistant();
            tools.add(Registry.register(BuiltInRegistries.ITEM,id(tier.name().toLowerCase(Locale.ROOT)+"_hammer"),
                new Hammer(tier,tier==Tiers.IRON||tier==Tiers.GOLD?5:4,props)));
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,id("main"),FabricItemGroup.builder()
          .title(Component.translatable("itemGroup.hammering.main")).icon(()->new ItemStack(tools.get(3)))
          .displayItems((ctx,out)->{
              tools.forEach(out::accept);
              for(int i=1;i<=3;i++)out.accept(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(AREA,i)));
          }).build());
        PlayerBlockBreakEvents.BEFORE.register((w,p,pos,state,be)->{
            if(!(p instanceof ServerPlayer)||busy.containsKey(p))return true;
            targets.remove(p);
            ItemStack tool=p.getMainHandItem();
            if(!p.isCreative()&&!p.isShiftKeyDown()&&depth(tool)>0){
                var side=face(p,pos);
                if(side!=null)targets.put(p,new Target(pos.immutable(),side,tool));
            }
            return true;
        });
        PlayerBlockBreakEvents.CANCELED.register((w,p,pos,state,be)->targets.remove(p));
        PlayerBlockBreakEvents.AFTER.register((w,p,pos,state,be)->{
            var target=targets.remove(p);
            if(p instanceof ServerPlayer sp && target!=null && target.pos.equals(pos))mine(sp,pos,state,target.face,target.stack);
        });
    }
}

