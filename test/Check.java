package dev.soldragontest;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.data_maps.DietEntryCache;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.tracking.*;
import com.mojang.authlib.GameProfile;
import dev.soldragon.DragonFoods;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@Mod("soldragontest")
public class Check {
    private boolean done;
    private static void require(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
    public Check() { NeoForge.EVENT_BUS.addListener(this::tick); }
    private void tick(ServerTickEvent.Post e) {
        var s=e.getServer();
        if (done || s.getTickCount()<25 || !Files.exists(Path.of(".soldragon-test"))
                || !"127.0.0.1".equals(s.getLocalIp()) || s.getPort()!=Integer.getInteger("soldragon.testPort",25589)) return;
        done=true;
        try {
            test(s);
            Files.writeString(Path.of("passed"),"OK");
        } catch(Throwable t) { t.printStackTrace(); }
        finally { s.halt(false); }
    }
    private static ServerPlayer join(MinecraftServer s, String name) {
        var p=new ServerPlayer(s,s.overworld(),new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()),name),
                ClientInformation.createDefault());
        var conn=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        NetworkRegistry.configureMockConnection(conn);
        s.getPlayerList().placeNewPlayer(conn,p,CommonListenerCookie.createInitial(p.getGameProfile(),false));
        require(!s.getPlayerList().isOp(p.getGameProfile()),"op");
        return p;
    }
    private static int count(ServerPlayer p) { return FoodList.get(p).getProgressInfo().foodsEaten; }
    private static void eat(ServerPlayer p, Item i) {
        var stack=i.getDefaultInstance();
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(p,stack,0,ItemStack.EMPTY));
        if(stack.isEmpty() || stack.getItem()!=i) System.out.println("CHECK mutated "+i+" -> "+stack);
    }
    private static void change(ServerPlayer p, Holder<DragonSpecies> form) {
        var h=DragonStateProvider.getData(p);
        h.setSpecies(p,form);
        if(form!=null && h.body()==null) h.setBody(p,by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody.getRandom(p.registryAccess(),form));
        if(form!=null && h.stage()==null) h.setRandomValidStage(p);
        require(h.isDragon()==(form!=null),"form "+form);
        if(p.connection!=null) NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
    }
    private static void test(MinecraftServer s) {
        var a=join(s,"SoLTesterA");
        var b=join(s,"SoLTesterB");
        var forms=s.registryAccess().registryOrThrow(DragonSpecies.REGISTRY).holders().toList();
        require(forms.size()>=3,"species registry");
        var cave=forms.stream().filter(f->f.key().location().getPath().equals("cave_dragon")).findFirst().orElseThrow();
        if(Files.exists(Path.of("restart"))) {
            change(a,cave);
            require(FoodList.get(a).hasEaten(Items.COAL) && count(a)==2,"restart count "+count(a));
            change(a,null);
            require(count(a)==1 && count(b)==1,"restart human");
            System.out.println("CHECK restart and reconnect passed");
            return;
        }
        change(a,null);
        change(b,null);
        var normal=BuiltInRegistries.ITEM.stream().filter(SOLCarrotConfig::shouldCount).toList();
        System.out.println("CHECK human pool "+normal.size());
        require(!SOLCarrotConfig.shouldCount(Items.COAL),"coal");
        var original=Items.COAL.getDefaultInstance();
        var emptied=new LivingEntityUseItemEvent.Finish(b,original,0,ItemStack.EMPTY);
        original.shrink(1);
        FoodTracker.onFoodEaten(emptied);
        eat(b,Items.COAL);
        require(count(b)==0,"human coal");
        eat(b,Items.APPLE);
        require(count(b)==1,"human apple");
        float base=a.getMaxHealth();
        for(var form:forms) {
            var list=FoodList.get(a);
            list.clearFood();
            change(a,form);
            var items=DietEntryCache.getDietItems(form);
            var extra=DragonFoods.of(list).bookEntries();
            System.out.println("CHECK "+form.key().location()+" diet="+items.size()+" extras="+extra.size());
            require(!items.isEmpty(),"empty diet");
            int n=0;
            for(var item:items) {
                String id=BuiltInRegistries.ITEM.getKey(item).toString();
                require(item.getDefaultInstance().getFoodProperties(a)!=null,"not edible "+id);
                eat(a,item);
                n++;
                if(!list.hasEaten(item) || count(a)!=n) System.out.println("CHECK issue "+id+" target="+n+" count="+count(a)+" eaten="+list.hasEaten(item)+" extra="+DragonFoods.of(list).extra(item)+" species="+DragonStateProvider.getData(a).speciesKey()+" "+list.serializeNBT(s.registryAccess()));
                require(list.hasEaten(item) && count(a)==n,"failed "+id+" count="+count(a));
                eat(a,item);
                require(count(a)==n,"duplicate "+id);
                require(list.getProgressInfo().milestonesAchieved()==Math.min(5,n/5),"milestone "+id);
                if(n==5) require(a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getModifier(com.cazsius.solcarrot.SOLCarrot.resourceLocation("health_gained")).amount()==4,"bonus HP "+a.getMaxHealth()+" base="+base);
            }
            require(n==items.size(),"partial");
            var snapshot=list.serializeNBT(s.registryAccess());
            list.clearFood();
            require(count(a)==0,"clear");
            list.deserializeNBT(s.registryAccess(),snapshot);
            require(count(a)==n,"restore");
            change(a,null);
            require(count(a)==n-extra.size(),"human leak "+count(a));
            require(a.getMaxHealth()==base+4*Math.min(5,(n-extra.size())/5),"human HP "+a.getMaxHealth());
            change(a,form);
            require(count(a)==n,"return");
            require(count(b)==1,"cross player");
        }
        var list=FoodList.get(a);
        list.clearFood();
        change(a,cave);
        original=Items.COAL.getDefaultInstance();
        emptied=new LivingEntityUseItemEvent.Finish(a,original,0,ItemStack.EMPTY);
        original.shrink(1);
        FoodTracker.onFoodEaten(emptied);
        require(count(a)==1 && emptied.getItem().isEmpty(),"empty event recovery");
        list.clearFood();
        change(a,null);
        for(var item:normal) list.addFood(item.getDefaultInstance());
        require(count(a)==normal.size(),"human pool mismatch");
        list.clearFood();
        eat(a,Items.APPLE);
        change(a,cave);
        a.getFoodData().setFoodLevel(5);
        a.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,Items.COAL.getDefaultInstance());
        a.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        try {
            var finish=net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("completeUsingItem");
            finish.setAccessible(true);
            finish.invoke(a);
        } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
        System.out.println("CHECK actual coal use food="+a.getFoodData().getFoodLevel()+" total="+count(a));
        require(count(a)==2,"mixed");
        for(var f:forms) if(f!=cave) {
            change(a,f);
            require(count(a)==1,"leaked coal");
        }
        change(a,cave);
        var clone=s.getPlayerList().respawn(a,false,net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        change(clone,cave);
        require(count(clone)==2,"clone");
        require(count(clone)==2 && count(b)==1,"final");
        System.out.println("CHECK all species, duplicate, human, health, save, clone, isolation passed");
    }
}
