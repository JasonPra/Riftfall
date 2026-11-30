package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;

/** Native schedule and bed-occupancy fixture; copied into sources only during QA. */
@EventBusSubscriber(modid="riftfall")
public final class CivicRoutineVerification {
    static int ticks;
    static VillageResident resident;
    static List<AssociationNpc> guards = new ArrayList<>();
    static AssociationNpc lone;
    static net.minecraft.world.entity.monster.Zombie threat;
    static void check(boolean b, String s) { if (!b) throw new AssertionError(s); }
    static BlockPos bed(ServerLevel l, int x, int z) {
        var foot = new BlockPos(x,-59,z);
        for (int dx=-5;dx<=5;dx++) for (int dz=-5;dz<=5;dz++) {
            var p=foot.offset(dx,-1,dz);
            l.getChunkAt(p);
            l.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        }
        l.setBlock(foot,Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH).setValue(BedBlock.PART,BedPart.FOOT),3);
        var head=foot.north();
        l.setBlock(head,Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH).setValue(BedBlock.PART,BedPart.HEAD),3);
        return head;
    }
    static AssociationNpc guard(ServerLevel l, int x, int z) {
        var head=bed(l,x,z);
        var n=AssociationEntities.STAFF.get().create(l);
        n.setRole(AssociationNpc.Role.GUARD);
        n.setPos(x+.5,-59,z+2.5);
        n.setHome(head);
        l.addFreshEntity(n);
        return n;
    }
    @SubscribeEvent public static void setup(ServerStartedEvent e) {
        if (!Boolean.getBoolean("riftfall.routineQA")) return;
        var l=e.getServer().overworld();
        e.getServer().tickRateManager().setTickRate(50);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,e.getServer());
        l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,e.getServer());
        l.setDayTime(14000);
        var head=bed(l,80,88);
        resident=AssociationEntities.RESIDENT.get().create(l);
        resident.setVillagerData(resident.getVillagerData().setProfession(VillagerProfession.LIBRARIAN));
        resident.setVillagerXp(1);
        resident.setPos(80.5,-59,90.5);
        resident.getBrain().setMemory(MemoryModuleType.HOME,GlobalPos.of(l.dimension(),head));
        l.addFreshEntity(resident);
        for(int i=0;i<4;i++) guards.add(guard(l,240+i*6,88));
        lone=guard(l,430,88);
        var actors = new ArrayList<LivingEntity>(guards);
        actors.add(resident); actors.add(lone);
        for (var n:actors) for (int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++)
            l.setChunkForced(n.chunkPosition().x+dx,n.chunkPosition().z+dz,true);

    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.routineQA")) return;
        ticks++;
        try {
            var l=e.getServer().overworld();
            if(ticks==360) {
                check(resident.isSleeping(),"Civilian did not sleep at night: "+resident.position()+" "+resident.getPersistentData());
                check(guards.stream().filter(Entity::isAlive).count()==4,"Guard lost");
                check(guards.stream().filter(LivingEntity::isSleeping).count()==2,"Night shift coverage/rest incorrect "+guards.stream().map(n -> n.getUUID()+" pos="+n.position()+" ticks="+n.tickCount+" sleep="+n.isSleeping()+" data="+n.getPersistentData()+" due="+CivicRestGoal.due(n)).toList());
                check(!lone.isSleeping(),"Small guard force slept at night");
                check(!resident.getBrain().hasMemoryValue(MemoryModuleType.MEETING_POINT),"Meeting retained");
                l.setDayTime(6000);
            }
            if(ticks==720) {
                check(!resident.isSleeping(),"Civilian failed to wake at dawn tick="+resident.tickCount+" pos="+resident.position()+" active="+CivicRestGoal.resting(resident));
                check(lone.isSleeping(),"Small guard force did not rest by day");
                check(guards.stream().filter(LivingEntity::isSleeping).count()==2,"Day shift coverage/rest incorrect");
                l.setDayTime(14000);
            }
            if(ticks==960) {
                check(resident.isSleeping(),"Civilian failed second night");
                threat=EntityType.ZOMBIE.create(l);
                threat.setNoAi(true); threat.setPos(82,-59,88);
                l.addFreshEntity(threat);
            }
            if(ticks==980) {
                check(!resident.isSleeping(),"Threat failed to interrupt sleep");
                threat.discard();
            }
            if(ticks==1240) {
                check(resident.isSleeping(),"Civilian did not resume rest after danger");
                System.out.println("CIVIC_ROUTINE_RESULT passed=true nightSleep=true twoShifts=true smallForceNight=true emergencyWake=true resume=true noMeeting=true");
                e.getServer().halt(false);
            }
        } catch(Throwable t) { t.printStackTrace(); System.out.println("CIVIC_ROUTINE_RESULT passed=false tick="+ticks);e.getServer().halt(false); }
    }
}
