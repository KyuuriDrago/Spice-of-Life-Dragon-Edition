package dev.soldragontest;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.data_maps.DietEntryCache;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.tracking.*;
import com.mojang.authlib.GameProfile;
import dev.soldragon.DragonFoods;
import dev.soldragon.SpeciesRules;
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
    private static final boolean PACK = Files.exists(Path.of("pack-profile"));
    private static final boolean DEFAULTS = Files.exists(Path.of("defaults"));
    private static List<Integer> expected(String species) {
        if(DEFAULTS) return List.of(5,10,15,20,25);
        return switch(species) {
            case "cave_dragon" -> List.of(2,4,6,8,10);
            case "forest_dragon" -> PACK ? List.of(5,10,15,20,25) : List.of(1,3,7,11,17);
            case "sea_dragon" -> PACK ? List.of(3,6,9,12,15) : List.of(1,2,4,6,9);
            default -> throw new AssertionError(species);
        };
    }

    private static void rulesTest() {
        var warnings=new ArrayList<String>();
        var rules=SpeciesRules.parse(List.of("addon:moon | diet | 2, 4, 6, 8, 10",
                "broken", "x:y | diet | 0", "x:z | shared | 3, 3", "x:a | diet | 2,1",
                "x:b | any | 1", "x:c | diet | 1", "x:c | diet | 2", "x:d | shared | 1,a"),warnings::add);
        require(warnings.size()==7 && rules.size()==1 && rules.values().iterator().next().thresholds().equals(expected("cave_dragon")),"rule validation");
    }

    private static void steps(ServerPlayer p, int n, List<Integer> thresholds) {
        var progress=FoodList.get(p).getProgressInfo();
        int expected=0;
        for(int step:thresholds) if(n>=step) expected++;
        require(progress.foodsEaten==n && progress.milestonesAchieved()==expected,"milestone at "+n+" for "+thresholds);
        boolean max=expected==thresholds.size();
        require(progress.hasReachedMax()==max && progress.nextMilestone()==(max?-1:thresholds.get(expected)),"next at "+n);
        if(!max) require(progress.foodsUntilNextMilestone()==thresholds.get(expected)-n,"distance at "+n);
        var modifier=p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .getModifier(com.cazsius.solcarrot.SOLCarrot.resourceLocation("health_gained"));
        require((modifier==null?0:modifier.amount())==4*expected,"incorrect health modifier at "+n);
    }

    private static void test(MinecraftServer s) {
        if (!DEFAULTS) rulesTest();
        var a=join(s,"SoLTesterA");
        var b=join(s,"SoLTesterB");
        var forms=s.registryAccess().registryOrThrow(DragonSpecies.REGISTRY).holders().toList();
        require(forms.size()>=3,"species registry");
        var cave=forms.stream().filter(f->f.key().location().getPath().equals("cave_dragon")).findFirst().orElseThrow();
        int mixed=DEFAULTS?2:1;
        if(Files.exists(Path.of("restart"))) {
            change(a,cave);
            require(FoodList.get(a).hasEaten(Items.COAL) && count(a)==mixed,"restart count "+count(a));
            require((DragonFoods.of(FoodList.get(a)).rule()==null)==DEFAULTS,"restored rule");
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
            String species=form.key().location().getPath();
            var thresholds=expected(species);
            var active=DragonFoods.of(list);
            require(DEFAULTS ? active.rule()==null : active.rule()!=null && active.rule().thresholds().equals(thresholds),"rule "+species);
            require(active.dietOnly()==(!DEFAULTS && (PACK || !species.equals("forest_dragon"))),"mode "+species);
            steps(a,0,thresholds);
            var items=DietEntryCache.getDietItems(form);
            var extra=DragonFoods.of(list).bookEntries();
            System.out.println("CHECK "+form.key().location()+" diet="+items.size()+" extras="+extra.size()+" thresholds="+thresholds);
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
                steps(a,n,thresholds);
                steps(b,1,List.of(5,10,15,20,25));
            }
            if(!DEFAULTS) require(list.getProgressInfo().hasReachedMax(),"unreachable "+species);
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
        MaxHealthHandler.updateFoodHPModifier(a);
        steps(a,normal.size(),List.of(5,10,15,20,25));
        change(a,cave);
        steps(a,DEFAULTS?normal.size():0,expected("cave_dragon"));
        change(a,null);
        steps(a,normal.size(),List.of(5,10,15,20,25));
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
        require(count(a)==mixed,"mixed");
        for(var f:forms) if(f!=cave) {
            change(a,f);
            var current=DragonFoods.of(FoodList.get(a));
            require(count(a)==(current.includes(Items.APPLE)?1:0),"leaked coal");
        }
        change(a,cave);
        var clone=s.getPlayerList().respawn(a,false,net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        change(clone,cave);
        require(count(clone)==mixed,"clone");
        require(count(clone)==mixed && count(b)==1,"final");
        System.out.println("CHECK all species, duplicate, human, health, save, clone, isolation passed");
    }
}
