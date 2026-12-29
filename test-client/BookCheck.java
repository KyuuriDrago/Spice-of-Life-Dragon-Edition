package dev.soldragoncheck;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import com.cazsius.solcarrot.client.gui.FoodBookScreen;
import com.cazsius.solcarrot.client.gui.elements.*;
import com.cazsius.solcarrot.tracking.FoodList;
import dev.soldragon.Score;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@Mod("soldragonbooktest")
public class BookCheck {
    private int step, elapsed;
    public BookCheck() { NeoForge.EVENT_BUS.addListener(this::tick); }

    private static Object field(Object o, Class<?> c, String name) throws Exception {
        var f=c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }
    private static void collect(UIElement item,List<String> labels) throws Exception {
        if(item instanceof UILabel label) labels.add(label.text);
        if(item.tooltip!=null) labels.add(item.tooltip);
        for(Object child:(List<?>)field(item,UIElement.class,"children")) collect((UIElement)child,labels);
    }
    private static void book(Minecraft mc, String... required) throws Exception {
        var screen=new FoodBookScreen(mc.player);
        mc.setScreen(screen);
        var labels=new ArrayList<String>();
        var pages=(List<?>)field(screen,FoodBookScreen.class,"pages");
        collect((UIElement)pages.getFirst(),labels);
        System.out.println("BOOK "+labels);
        for(String target:required)
            if(labels.stream().noneMatch(s->s.replaceAll(" +","").contains(target.replace(" ",""))))
                throw new AssertionError("Missing "+target);
    }
    private static void tooltip(Minecraft mc, Item item, int weight) {
        var lines=item.getDefaultInstance().getTooltipLines(Item.TooltipContext.of(mc.level),
                mc.player,TooltipFlag.Default.NORMAL);
        var actual=lines.stream().map(t->t.getString()).filter(t->t.startsWith("Discovery points:")).toList();
        if(!actual.equals(weight<0?List.of():List.of("Discovery points: "+weight)))
            throw new AssertionError("Unexpected tooltip for "+item+": "+actual);
    }
    private void tick(ClientTickEvent.Post e) {
        if(!Files.exists(Path.of(".test-book")) || step<0) return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || mc.player.tickCount<25 || mc.getOverlay()!=null) return;
        try {
            var p=mc.player;
            var state=DragonStateProvider.getData(p);
            var cave=p.registryAccess().registryOrThrow(DragonSpecies.REGISTRY).holders()
                    .filter(h->h.key().location().getPath().equals("cave_dragon")).findFirst().orElseThrow();
            if(step==0) {
                state.setSpecies(p,null);
                FoodList.get(p).clearFood();
                book(mc,"0/10");
                tooltip(mc,Items.APPLE,-1);
                state.setSpecies(p,cave);
                if(state.body()==null) state.setBody(p,by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody.getRandom(p.registryAccess(),cave));
                if(state.stage()==null) state.setRandomValidStage(p);
                if(!state.isDragon()) throw new AssertionError("Incomplete cave form");
                var list=FoodList.get(p);
                tooltip(mc,Items.CHARCOAL,8);
                tooltip(mc,Items.APPLE,-1);
                list.addFood(Items.COAL.getDefaultInstance());
                book(mc,"1 pt","1/13","0/6","Points to next milestone: 1","Available discovery points: 20");
                list.addFood(Items.CHARCOAL.getDefaultInstance());
                book(mc,"9 pt","2/13","6/6");
                Files.writeString(Path.of("ready"),"reload");
                step=1;
            } else if(step==1) {
                if(++elapsed>600) throw new AssertionError("No rules received");
                if(!state.isDragon()) state.setSpecies(p,cave);
                var list=FoodList.get(p);
                var score=Score.of(list.getProgressInfo());
                if(score==null || score.rule().weight("minecraft:coal")!=3) return;
                list.clearFood();
                list.addFood(Items.COAL.getDefaultInstance());
                book(mc,"3 pt","1/13","1/5","Next target: 4 points","Previous target: 3 points",
                        "1 Heart per Milestone","3 Hearts per Milestone");
                tooltip(mc,Items.COAL,3);
                state.setSpecies(p,null);
                book(mc,"0/10");
                tooltip(mc,Items.COAL,-1);
                Files.writeString(Path.of("passed"),"OK");
                System.out.println("BOOK PASS");
                step=-1;
                mc.stop();
            }
        } catch(Throwable ex) {
            ex.printStackTrace();
            step=-1;
            mc.stop();
        }
    }
}
