package com.yazzooyazoo.cwflash.devtest;

import com.yazzooyazoo.cwflash.*;
import com.yazzooyazoo.cwflash.network.*;
import com.yazzooyazoo.cwflash.stand.*;
import com.yazzooyazoo.cwflash.resonance.*;
import com.yazzooyazoo.cwflash.resonance.breach.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.projectile.*;
import lucraft.mods.lucraftcore.superpowers.*;
import lucraft.mods.lucraftcore.superpowers.abilities.Ability;
import lucraft.mods.lucraftcore.superpowers.abilities.supplier.*;
import lucraft.mods.speedsterheroes.SpeedsterHeroes;
import lucraft.mods.speedsterheroes.abilities.*;
import lucraft.mods.speedsterheroes.entities.EntityLightning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.registries.IForgeRegistry;

import java.io.File;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.BooleanSupplier;

@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public class VisualTest {
    static int t = -1, titleTicks, at = 100; static boolean created;
    static final TreeMap<Integer, List<Runnable>> PLAN = new TreeMap<>();
    static Minecraft mc() { return Minecraft.getMinecraft(); }
    static EntityPlayerMP p() { return mc().getIntegratedServer().getPlayerList().getPlayers().get(0); }
    static WorldServer w() { return p().getServerWorld(); }
    static void run(int d, Runnable r) { at += d; PLAN.computeIfAbsent(at, k -> new ArrayList<>()).add(r); }
    static void srv(int d, Runnable r) { run(d, () -> mc().getIntegratedServer().addScheduledTask(() -> { try { r.run(); } catch (Throwable x) { System.out.println("CWTEST FAIL exception " + x); x.printStackTrace(System.out); } })); }
    static void check(int d, String n, BooleanSupplier b) { srv(d, () -> System.out.println("CWTEST " + (b.getAsBoolean() ? "PASS " : "FAIL ") + n)); }
    static void shot(int d, String n) { run(d, () -> net.minecraft.util.ScreenShotHelper.saveScreenshot(new File("."), n + ".png", mc().displayWidth, mc().displayHeight, mc().getFramebuffer())); }
    static void cmd(String c) { run(0, () -> mc().player.sendChatMessage("/" + c)); }
    static Ability phasing() { for (Ability a : Ability.getAbilities(p())) if (a instanceof AbilityPhasing) return a; return null; }
    static ItemStack ring() { NonNullList<ItemStack> l = NonNullList.create(); SpeedsterHeroes.Items.ring.getSubItems(CreativeTabs.SEARCH, l); for (ItemStack s : l) if (full(Outfits.fromRing(s))) return s.copy(); System.out.println("CWTEST rings " + l.size()); return ItemStack.EMPTY; }
    static boolean full(List<ItemStack> o) { return o.stream().allMatch(Speedsters::isSuitPiece); }
    static TileSuitStand stand(int x) { return (TileSuitStand) w().getTileEntity(new BlockPos(x, 4, 6)); }
    static void use(BlockPos b) { p().interactionManager.processRightClickBlock(p(), w(), p().getHeldItemMainhand(), EnumHand.MAIN_HAND, b, EnumFacing.NORTH, .5f, .5f, 0); }
    static ItemStack worn(EntityEquipmentSlot s) { return p().getItemStackFromSlot(s); }
    static EntityZombie zombie; static List<EntityMinecart> carts = new ArrayList<>();
    static void hold(boolean on) { Ability a = phasing(); if (on) a.onKeyPressed(); else a.onKeyReleased(); }
    static long hash() { java.awt.image.BufferedImage i = ScreenShotHelper.createScreenshot(mc().displayWidth, mc().displayHeight, mc().getFramebuffer()); long h = 0; for (int y = i.getHeight() / 5; y < i.getHeight() * 7 / 10; y += 2) for (int x = i.getWidth() / 5; x < i.getWidth() * 4 / 5; x += 2) h = h * 31 + i.getRGB(x, y); return h; }
    static long before;

    static Ability res(Class<?> c) { for (Ability a : Ability.getAbilities(p())) if (c.isInstance(a)) return a; return null; }
    static boolean use(Class<?> c) { Ability a = res(c); a.setCooldown(0); boolean locked = !a.isUnlocked(); a.onKeyPressed(); boolean did = a.getCooldown() > 0; if (!did) System.out.println("CWTEST note " + c.getSimpleName() + " did nothing, locked=" + locked); return did; }
    static void look(double x, double y, double z, float yaw, float pitch) { p().connection.setPlayerLocation(x, y, z, yaw, pitch); p().rotationYaw = yaw; p().rotationYawHead = yaw; p().rotationPitch = pitch; }
    static void box(int x1, int y1, int z1, int x2, int y2, int z2, net.minecraft.block.Block b) { for (BlockPos q : BlockPos.getAllInBox(x1, y1, z1, x2, y2, z2)) w().setBlockState(q, b.getDefaultState()); }
    static EntityZombie zom(double x, double y, double z) { EntityZombie e = new EntityZombie(w()); e.setPosition(x, y, z); e.setNoAI(true); e.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); w().spawnEntity(e); return e; }
    static Entity thing; static EntityZombie z1, z2; static float hp; static EntityPig pig;
    static int breachEntities() { int n = 0; for (Entity e : w().loadedEntityList) if (e instanceof EntityBreach) n++; return n; }
    static String at(Entity e) { return String.format("%.1f %.1f %.1f v %.2f %.2f %.2f dim %d", e.posX, e.posY, e.posZ, e.motionX, e.motionY, e.motionZ, e.dimension); }

    static void resonance() {
        srv(10, () -> { look(100.5, 4, 0.5, 0, 0); p().setHeldItem(EnumHand.MAIN_HAND, new ItemStack(ModBlocks.TUNING_CRYSTAL)); });
        srv(60, () -> { ItemStack s = p().getHeldItemMainhand(); s.useItemRightClick(w(), p(), EnumHand.MAIN_HAND); });
        check(5, "crystal gives Resonance and is used up", () -> Resonance.has(p()) && p().getHeldItemMainhand().isEmpty());
        srv(1, () -> { p().setHeldItem(EnumHand.MAIN_HAND, new ItemStack(ModBlocks.TUNING_CRYSTAL)); p().getHeldItemMainhand().useItemRightClick(w(), p(), EnumHand.MAIN_HAND); });
        check(1, "second crystal is refused", () -> !p().getHeldItemMainhand().isEmpty());
        check(5, "breach and pulse locked at level 1", () -> !res(AbilityBreach.class).isUnlocked() && !res(AbilityPulse.class).isUnlocked() && res(AbilityShockwave.class).isUnlocked() && res(AbilityEchoSight.class).isUnlocked());
        // past
        srv(1, () -> { p().setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); box(98, 4, 5, 102, 6, 5, Blocks.BRICK_BLOCK); });
        srv(5, () -> { p().interactionManager.tryHarvestBlock(new BlockPos(100, 5, 5)); p().interactionManager.tryHarvestBlock(new BlockPos(100, 4, 5)); p().interactionManager.tryHarvestBlock(new BlockPos(101, 5, 5)); z1 = zom(102.5, 4, 3.8); });
        srv(5, () -> z1.attackEntityFrom(DamageSource.causePlayerDamage(p()), 100));
        srv(30, () -> { look(99.6, 4, 0.6, 0, 3); });
        srv(5, () -> System.out.println("CWTEST " + (use(AbilityEchoSight.class) ? "PASS" : "FAIL") + " saw the past"));
        shot(40, "past"); check(1, "gained xp", () -> ((AbilityContainerSuperpower) SuperpowerHandler.getSuperpowerCapability(p()).getAbilityContainer(Ability.EnumAbilityContext.SUPERPOWER)).getXP() > 0);
        srv(1, () -> look(140.5, 4, 0.5, 0, 0)); srv(40, () -> System.out.println("CWTEST " + (!use(AbilityEchoSight.class) ? "PASS" : "FAIL") + " nothing to see far away"));
        // imprint: an item a zombie dropped shows the nearest living zombie, in a small house
        srv(1, () -> { box(148, 3, 18, 156, 3, 26, Blocks.PLANKS); box(148, 4, 18, 156, 6, 26, Blocks.COBBLESTONE); box(149, 4, 19, 155, 6, 25, Blocks.AIR); box(148, 7, 18, 156, 7, 26, Blocks.PLANKS); box(152, 4, 18, 152, 5, 18, Blocks.AIR); box(149, 4, 24, 150, 4, 25, Blocks.CRAFTING_TABLE); box(155, 4, 19, 155, 5, 19, Blocks.BOOKSHELF); z2 = zom(152.5, 4, 22.5); z2.rotationYaw = 180; z2.rotationYawHead = 180; pig = new EntityPig(w()); pig.setPosition(154.5, 4, 24.5); pig.setNoAI(true); w().spawnEntity(pig);
            EntityItem flesh = new EntityItem(w(), p().posX, p().posY, p().posZ, new ItemStack(Items.ROTTEN_FLESH)); net.minecraftforge.common.ForgeHooks.onLivingDrops(z2, DamageSource.GENERIC, new ArrayList<>(Collections.singletonList(flesh)), 0, true); flesh.setNoPickupDelay(); flesh.onCollideWithPlayer(p()); });
        srv(5, () -> { for (int i = 0; i < 36; i++) if (p().inventory.getStackInSlot(i).getItem() == Items.ROTTEN_FLESH) { p().setHeldItem(EnumHand.MAIN_HAND, p().inventory.getStackInSlot(i).copy()); } p().inventory.setInventorySlotContents(20, ItemStack.EMPTY); look(140.5, 4, 0.5, 0, 22); });
        srv(5, () -> System.out.println("CWTEST " + (use(AbilityEchoSight.class) ? "PASS" : "FAIL") + " saw the zombie this came from")); shot(40, "scene_inside"); srv(1, () -> look(140.5, 4.6, 1.4, 0, 30)); shot(10, "scene_close");
        srv(1, () -> { p().setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.STICK)); System.out.println("CWTEST " + (!use(AbilityEchoSight.class) ? "PASS" : "FAIL") + " an ordinary stick has no echo"); });
        srv(1, () -> { p().setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.BED)); box(97, 4, -24, 97, 8, -24, Blocks.LOG); box(95, 7, -26, 99, 8, -22, Blocks.LEAVES); box(97, 9, -24, 97, 9, -24, Blocks.LEAVES); w().setBlockState(new BlockPos(100, 4, -20), Blocks.BED.getDefaultState()); box(103, 3, -25, 106, 3, -22, Blocks.WATER); p().setSpawnPoint(new BlockPos(100, 4, -20), true); System.out.println("CWTEST " + (use(AbilityEchoSight.class) ? "PASS" : "FAIL") + " saw home"); }); shot(40, "scene_outside");
        srv(1, () -> p().setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY)); srv(250, () -> { z2.setDead(); pig.setDead(); });
        // shockwave
        srv(1, () -> { look(180.5, 4, 0.5, 0, 0); box(176, 4, 7, 184, 7, 7, Blocks.GLASS); z1 = zom(180.5, 4, 4.5); z2 = zom(180.5, 4, -3.5); hp = z1.getHealth(); });
        run(40, () -> { for (Ability a : Ability.getAbilities(mc().player)) if (a instanceof AbilityShockwave) new lucraft.mods.lucraftcore.superpowers.abilitybar.SuperpowerAbilityBarEntry(a).onButtonPress(); }); shot(5, "shockwave");
        check(5, "real key press sent a shockwave that hurt and threw the zombie", () -> { System.out.println("CWTEST zombie " + at(z1) + " hp " + z1.getHealth()); return z1.getHealth() < hp; });
        check(1, "zombie behind was not hit", () -> z2.getHealth() == z2.getMaxHealth());
        check(1, "glass shattered", () -> w().isAirBlock(new BlockPos(180, 5, 7)));
        srv(10, () -> { z1.setDead(); z2.setDead(); EntityTippedArrow a = new EntityTippedArrow(w(), 180.5, 5.6, 5.5); a.shoot(0, 0.05, -1, 0.8f, 0); w().spawnEntity(a); thing = a; });
        srv(1, () -> use(AbilityShockwave.class)); check(1, "arrow turned around", () -> thing.motionZ > 0.5);
        srv(60, () -> { hp = p().getHealth(); look(180.5, 4, 0.5, 0, 90); }); srv(5, () -> use(AbilityShockwave.class));
        check(8, "launched into the air", () -> { System.out.println("CWTEST height " + p().posY); return p().posY > 6; }); check(60, "landed unhurt", () -> { System.out.println("CWTEST hp " + p().getHealth() + " y " + p().posY); return p().getHealth() >= hp && p().posY < 4.1; });
        // levels
        for (int n = 0; n < 12; n++) srv(1, () -> ((AbilityContainerSuperpower) SuperpowerHandler.getSuperpowerCapability(p()).getAbilityContainer(Ability.EnumAbilityContext.SUPERPOWER)).addXP(1000, false));
        check(10, "levelled to the top, breach and pulse unlocked", () -> Resonance.level(p()) == Resonance.MAX_LEVEL && res(AbilityBreach.class).isUnlocked() && res(AbilityPulse.class).isUnlocked());
        // pulse
        srv(1, () -> { box(216, 4, 5, 226, 8, 5, Blocks.STONE); z1 = zom(219.5, 4, 8.5); z2 = zom(222.5, 4, 10.5); SuperpowerHandler.setSuperpower(z2, Resonance.POWER); look(220.5, 4, 0.5, 0, 0); });
        srv(60, () -> System.out.println("CWTEST " + (use(AbilityPulse.class) ? "PASS" : "FAIL") + " pulse")); shot(25, "pulse");
        srv(1, () -> { z1.setDead(); z2.setDead(); });
        // breaches: one on a wall, one on the far wall, 20 blocks away
        srv(1, () -> { box(260, 4, 8, 270, 8, 8, Blocks.STONEBRICK); box(260, 4, -12, 270, 8, -12, Blocks.SANDSTONE); look(263.5, 4, 2.5, 0, 0); });
        check(50, "first breach opens", () -> use(AbilityBreach.class) && Breaches.of(p()).size() == 1); shot(20, "breach_unlinked");
        srv(1, () -> look(267.5, 4, -6.5, 180, 0)); check(20, "second breach opens", () -> use(AbilityBreach.class) && Breaches.of(p()).size() == 2);
        check(5, "both can be seen", () -> breachEntities() == 2); shot(15, "breach_wall_2");
        srv(1, () -> look(265.5, 4, 4, 30, 0)); shot(25, "breach_wall_1");
        srv(1, () -> { EntityTippedArrow a = new EntityTippedArrow(w(), 263.5, 5.2, 1.5); a.shoot(0, 0, 1, 3f, 0); w().spawnEntity(a); thing = a; });
        check(4, "fast arrow went through and flies out the other side", () -> { System.out.println("CWTEST arrow " + at(thing)); return thing.posZ < 0 && thing.motionZ > 1; });
        srv(1, () -> { EntityItem i = new EntityItem(w(), 263.5, 5, 7.3, new ItemStack(Items.DIAMOND)); i.motionZ = .3; w().spawnEntity(i); thing = i; }); check(6, "item went through", () -> { System.out.println("CWTEST item " + at(thing)); return thing.posZ < 0; });
        srv(1, () -> { thing = z1 = zom(263.5, 4, 7.6); }); check(5, "zombie went through", () -> z1.posZ < 0); srv(1, () -> z1.setDead());
        srv(1, () -> look(263.5, 4, 5.5, 0, 0)); run(10, () -> net.minecraft.client.settings.KeyBinding.setKeyBindState(mc().gameSettings.keyBindForward.getKeyCode(), true));
        run(14, () -> net.minecraft.client.settings.KeyBinding.setKeyBindState(mc().gameSettings.keyBindForward.getKeyCode(), false));
        check(5, "player walked in and out the other side, facing out", () -> { System.out.println("CWTEST player " + at(p()) + " yaw " + p().rotationYaw); return p().posZ < 0 && Math.abs(MathHelper.wrapDegrees(p().rotationYaw)) < 5; });
        // floor hole under a zombie
        srv(30, () -> { look(267.5, 4, 0.5, 0, 0); z1 = zom(267.5, 4, 5.5); }); srv(20, () -> { p().setSneaking(true); look(267.5, 4, 0.5, 0, 8); p().setSneaking(true); use(AbilityBreach.class); p().setSneaking(false); });
        check(6, "hole opened under the zombie and swallowed it", () -> { System.out.println("CWTEST zombie " + at(z1)); return Breaches.of(p()).size() == 2 && z1.posZ < 0; }); srv(1, () -> z1.setDead());
        srv(1, () -> look(265.5, 5, 2.5, -35, 35)); shot(20, "breach_floor"); srv(1, () -> { p().timeUntilPortal = 100; look(267.5, 4, 4.0, 0, 55); }); shot(15, "breach_floor_down"); run(1, () -> mc().gameSettings.thirdPersonView = 1); shot(6, "breach_third_person"); run(1, () -> mc().gameSettings.thirdPersonView = 0);
        srv(1, () -> { p().timeUntilPortal = 0; hp = p().getHealth(); look(267.5, 24, 5.5, 0, 0); }); check(50, "fell into the hole and came out unhurt", () -> { System.out.println("CWTEST player " + at(p()) + " hp " + p().getHealth()); return p().posZ < 1 && p().getHealth() >= hp; });
        // close
        srv(10, () -> { Breach b = Breaches.of(p()).get(0); System.out.println("CWTEST aim " + b.pos + " " + b.facing); p().timeUntilPortal = 60; look(b.pos.x, 4, b.pos.z + 5, 180, 0); }); check(20, "looking at one closes both", () -> use(AbilityBreach.class) && Breaches.of(p()).isEmpty()); check(5, "they are gone", () -> breachEntities() == 0);
        // between dimensions
        srv(1, () -> look(265.5, 4, 2.5, 0, 0)); check(20, "breach in the overworld", () -> use(AbilityBreach.class));
        srv(5, () -> p().changeDimension(-1, (world, e, yaw) -> { for (BlockPos q : BlockPos.getAllInBox(-5, 60, -5, 5, 66, 8)) world.setBlockState(q, q.getY() == 60 || q.getZ() == 8 ? Blocks.NETHER_BRICK.getDefaultState() : Blocks.AIR.getDefaultState()); e.setLocationAndAngles(.5, 61, .5, 0, 0); }));
        srv(80, () -> look(.5, 61, .5, 0, 0)); check(20, "linked from the Nether", () -> p().dimension == -1 && use(AbilityBreach.class) && Breaches.of(p()).size() == 2); shot(20, "breach_nether");
        srv(1, () -> { thing = new EntityItem(w(), .5, 62, 7.3, new ItemStack(Items.EMERALD)); thing.motionZ = .3; w().spawnEntity(thing); });
        check(10, "item left the Nether", () -> { for (Entity e : mc().getIntegratedServer().getWorld(0).loadedEntityList) if (e instanceof EntityItem && ((EntityItem) e).getItem().getItem() == Items.EMERALD) return true; return false; });
        srv(1, () -> look(.5, 61, 7.6, 0, 0)); check(60, "walked home from the Nether", () -> { System.out.println("CWTEST player " + at(p())); return p().dimension == 0 && p().posZ < 8 && p().posZ > 4 && p().posX > 260; });
        check(1, "still has the power after changing dimension", () -> Resonance.level(p()) == Resonance.MAX_LEVEL && res(AbilityBreach.class).isUnlocked());
        srv(1, () -> { CWConfig.breachSeconds = 5; look(265.5, 4, -3.5, 180, 0); p().timeUntilPortal = 60; }); srv(20, () -> use(AbilityBreach.class)); check(115, "breaches close by themselves", () -> Breaches.of(p()).isEmpty() && breachEntities() == 0);
        resonance2();
    }

    static int liveUpdates; static double pigX;
    static EntityZombie walker;
    static void walk(int ticks, double dx, double dz) { for (int i = 0; i < ticks; i++) srv(1, () -> { walker.setPosition(walker.posX + dx, walker.posY, walker.posZ + dz); walker.onGround = true; walker.rotationYaw = walker.rotationYawHead = (float) Math.toDegrees(Math.atan2(-dx, dz)); }); }
    static Ability superSpeed(net.minecraft.entity.EntityLivingBase e) { for (Ability a : Ability.getAbilities(e)) if (a instanceof AbilitySuperSpeed) return a; return null; }

    static void resonance2() {
        srv(1, () -> { CWConfig.breachSeconds = 90; look(300.5, 4, 0.5, 0, 12); p().setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); p().inventory.clear(); });
        // lens on the head, and trails
        srv(50, () -> { p().setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(ModBlocks.ECHO_GOGGLES)); walker = zom(294.5, 4, 5.5); });
        check(5, "lens works for someone with Resonance", () -> EchoGoggles.isWornBy(p())); walk(45, 0.28, 0.03); shot(5, "lens_trail");
        run(1, () -> mc().gameSettings.thirdPersonView = 2); run(1, () -> mc().gameSettings.fovSetting = 22); srv(1, () -> look(300.5, 4, 0.5, 0, 0)); shot(12, "goggles_front");
        run(1, () -> { mc().player.renderYawOffset = 0; }); srv(1, () -> look(300.5, 4, 0.5, 0, 25)); shot(12, "goggles_above"); run(1, () -> mc().gameSettings.thirdPersonView = 1); srv(1, () -> look(300.5, 4, 0.5, 0, 0)); shot(12, "goggles_back");
        run(1, () -> { mc().gameSettings.thirdPersonView = 0; mc().gameSettings.fovSetting = 35; }); srv(1, () -> { EntityZombie z = zom(300.5, 4, 3.3); z.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(ModBlocks.ECHO_GOGGLES)); z.rotationYaw = z.renderYawOffset = z.rotationYawHead = 125; thing = z; p().setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY); }); shot(25, "goggles_side");
        srv(1, () -> { thing.setDead(); p().setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(ModBlocks.ECHO_GOGGLES)); look(300.5, 4, 0.5, 0, 12); }); run(1, () -> mc().gameSettings.fovSetting = 70); shot(10, "goggles_view");
        // a vision that moves
        srv(1, () -> { walker.setDead(); box(318, 4, 14, 330, 4, 14, Blocks.PLANKS); box(318, 4, 22, 330, 4, 22, Blocks.COBBLESTONE); box(322, 4, 18, 322, 6, 18, Blocks.LOG); walker = zom(320.5, 4, 16.5); EntityItem flesh = new EntityItem(w(), p().posX, p().posY, p().posZ, new ItemStack(Items.ROTTEN_FLESH)); net.minecraftforge.common.ForgeHooks.onLivingDrops(walker, DamageSource.GENERIC, new ArrayList<>(Collections.singletonList(flesh)), 0, true); flesh.setNoPickupDelay(); flesh.onCollideWithPlayer(p()); });
        srv(5, () -> { for (int i = 0; i < 36; i++) if (p().inventory.getStackInSlot(i).getItem() == Items.ROTTEN_FLESH) { ItemStack f = p().inventory.getStackInSlot(i).copy(); p().inventory.setInventorySlotContents(i, ItemStack.EMPTY); p().setHeldItem(EnumHand.MAIN_HAND, f); break; } look(300.5, 4.5, 1.2, 0, 28); });
        srv(5, () -> System.out.println("CWTEST " + (use(AbilityEchoSight.class) ? "PASS" : "FAIL") + " vision with the lens")); shot(3, "vision_start"); walk(22, 0.12, 0.05); shot(1, "vision_live1"); walk(30, 0.12, 0.05); shot(1, "vision_live2");
        check(6, "the vision follows the zombie", () -> OpenVision.of(p()) != null && OpenVision.of(p()).getPlace().distanceTo(walker.getPositionVector()) < 0.5);
        // breach into it
        srv(1, () -> look(300.5, 4, 0.5, 0, 5)); check(10, "breach opens into the vision", () -> { boolean did = use(AbilityBreach.class); List<Breach> b = Breaches.of(p()); for (Breach x : b) System.out.println("CWTEST breach at " + x.pos + " " + x.facing + " zombie " + at(walker)); return did && b.size() == 2 && b.stream().anyMatch(x -> x.pos.distanceTo(walker.getPositionVector()) < 5); });
        check(2, "the vision is over", () -> OpenVision.of(p()) == null); shot(30, "through_into_vision");
        srv(1, () -> { p().timeUntilPortal = 40; look(299.0, 4, 2.0, -35, 2); }); shot(15, "through_angle");
        run(1, () -> net.minecraft.client.settings.KeyBinding.setKeyBindState(mc().gameSettings.keyBindForward.getKeyCode(), false));
        srv(40, () -> { Vec3d b = Breaches.of(p()).get(1).pos; look(b.x, 4, b.z, 0, 0); }); check(15, "stepped through to the zombie", () -> { System.out.println("CWTEST player " + at(p())); return p().getDistance(walker) < 6; }); shot(10, "arrived");
        srv(1, () -> { walker.setDead(); Breaches.forgetEverything(); p().setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); });
        // see through: between two very different rooms
        srv(1, () -> { box(340, 4, 8, 350, 9, 8, Blocks.STONEBRICK); box(360, 3, 0, 374, 9, 14, Blocks.PRISMARINE); box(361, 4, 1, 373, 8, 13, Blocks.AIR); box(361, 8, 1, 373, 8, 13, Blocks.SEA_LANTERN); box(364, 4, 5, 364, 6, 5, Blocks.GOLD_BLOCK); box(370, 4, 4, 370, 5, 4, Blocks.EMERALD_BLOCK); box(367, 4, 2, 367, 4, 2, Blocks.BOOKSHELF); pig = new EntityPig(w()); pig.setPosition(368.5, 4, 7.5); pig.setNoAI(true); w().spawnEntity(pig); look(367.5, 4, 7.5, 0, 0); });
        srv(50, () -> use(AbilityBreach.class)); srv(20, () -> look(345.5, 4, 2.5, 0, 0)); srv(40, () -> use(AbilityBreach.class)); srv(1, () -> look(345.5, 4, 5.2, 0, 8)); shot(40, "through_room");
        srv(1, () -> look(347.5, 4, 5.0, 33, 5)); shot(10, "through_room_side"); srv(1, () -> { Breaches.forgetEverything(); pig.setDead(); });
        srv(1, () -> { p().setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY); look(400.5, 4, 0.5, 0, 0); });
        // barrier
        srv(50, () -> { res(AbilityBarrier.class).setCooldown(0); res(AbilityBarrier.class).onKeyPressed(); hp = p().getHealth(); EntityTippedArrow a = new EntityTippedArrow(w(), 400.5, 5.6, 12.5); a.shoot(0, 0.03, -1, 1.6f, 0); w().spawnEntity(a); thing = a; z1 = zom(400.5, 4, 2.2); z1.setNoAI(false); });
        shot(8, "barrier"); check(4, "barrier is up and the arrow bounced", () -> { System.out.println("CWTEST arrow " + at(thing)); return AbilityBarrier.isUp(p()) && p().getHealth() >= hp && thing.motionZ >= 0; });
        srv(5, () -> { p().hurtResistantTime = 0; z1.attackEntityAsMob(p()); }); check(1, "attack from the front is blocked", () -> p().getHealth() >= hp);
        srv(15, () -> { p().hurtResistantTime = 0; z2 = zom(400.5, 4, -1.0); z2.attackEntityAsMob(p()); }); check(1, "attack from behind is not", () -> p().getHealth() < hp);
        srv(1, () -> { res(AbilityBarrier.class).onKeyReleased(); z1.setDead(); z2.setDead(); p().setHealth(20); }); check(2, "barrier down", () -> !AbilityBarrier.isUp(p()));
        // quake
        srv(5, () -> { look(430.5, 4, 0.5, 0, 20); }); srv(50, () -> { box(430, 4, 8, 432, 4, 9, Blocks.STONE); z1 = zom(430.5, 4, 5.5); z2 = zom(433.5, 4, 30.5); z1.setNoAI(false); z1.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.SLOWNESS, 200, 9)); });
        srv(12, () -> { hp = z1.getHealth(); System.out.println("CWTEST " + (use(AbilityQuake.class) ? "PASS" : "FAIL") + " quake starts"); }); shot(6, "quake"); shot(3, "quake2");
        check(6, "quake threw the near zombie, not the far one", () -> { System.out.println("CWTEST zombie " + at(z1) + " hp " + z1.getHealth()); return z1.getHealth() < hp && z2.getHealth() == z2.getMaxHealth(); });
        srv(30, () -> { z1.setDead(); z2.setDead(); });
        srv(1, () -> { z1 = zom(430.5, 4, 6.5); SuperpowerHandler.setSuperpower(z1, Resonance.POWER); look(430.5, 4, 0.5, 0, 3); });
        srv(25, () -> System.out.println("CWTEST " + (use(AbilityDiscord.class) ? "PASS" : "FAIL") + " discord hits")); shot(10, "discord");
        check(3, "target is out of tune", () -> AbilityDiscord.isOutOfTune(z1)); srv(1, () -> z1.setDead());
        srv(1, () -> { w().setBlockState(new BlockPos(430, 4, 3), Blocks.AIR.getDefaultState()); net.minecraft.entity.item.EntityArmorStand s = new net.minecraft.entity.item.EntityArmorStand(w(), 430.5, 4, 2.3); s.rotationYaw = 155; s.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(ModBlocks.ECHO_GOGGLES)); w().spawnEntity(s); thing = s; }); shot(20, "lens_close"); srv(1, () -> thing.setDead());
        // danger
        srv(5, () -> { z1 = zom(434.5, 4, -4.5); z1.setAttackTarget(p()); }); shot(7, "danger"); srv(5, () -> z1.setDead());
        run(1, () -> { int n = 0; for (ResourceLocation r : net.minecraftforge.fml.common.registry.ForgeRegistries.SOUND_EVENTS.getKeys()) if (r.getResourceDomain().equals("cwflash")) { net.minecraft.client.audio.SoundEventAccessor a = mc().getSoundHandler().getAccessor(r); if (a != null && a.getSubtitle() != null && !a.getSubtitle().getFormattedText().contains("subtitles.")) n++; else System.out.println("CWTEST sound problem " + r); } System.out.println("CWTEST " + (n == 12 ? "PASS " : "FAIL ") + n + " sounds load"); });
        srv(1, () -> { p().setHealth(20); p().setFire(0); p().extinguish(); });
        srv(1, () -> look(0.5, 4, 0.5, 0, 5)); srv(60, () -> {});
    }

    static void plan() {
        cmd("gamerule doDaylightCycle false"); cmd("gamerule doMobSpawning false"); cmd("time set 5000"); cmd("gamemode 0"); cmd("tp @p 0.5 4 0.5 0 5"); resonance();
        srv(10, () -> { try {
            IForgeRegistry<?> reg = null; for (Field f : SuperpowerHandler.class.getDeclaredFields()) if (IForgeRegistry.class.isAssignableFrom(f.getType())) { f.setAccessible(true); reg = (IForgeRegistry<?>) f.get(null); }
            System.out.println("CWTEST powers " + reg.getKeys());
            SuperpowerHandler.setSuperpower(p(), (Superpower) reg.getValue(new ResourceLocation("speedsterheroes:speedforce")));
        } catch (Exception e) { throw new RuntimeException(e); } });
        for (int n = 0; n < 60; n++) srv(1, () -> { AbilityContainer c = SuperpowerHandler.getSuperpowerCapability(p()).getAbilityContainer(Ability.EnumAbilityContext.SUPERPOWER); if (c instanceof AbilityContainerSuperpower) ((AbilityContainerSuperpower) c).addXP(50000, false); SuperpowerHandler.syncToAll(p()); });
        check(40, "is a speedster", () -> Speedsters.isSpeedster(p()));
        srv(1, () -> { for (Ability a : Ability.getAbilities(p())) System.out.println("CWTEST ability " + a.getClass().getSimpleName() + " unlocked=" + a.isUnlocked()); });
        // discord on a real speedster
        srv(5, () -> superSpeed(p()).setEnabled(true)); check(3, "super speed on", () -> superSpeed(p()).isEnabled());
        srv(1, () -> AbilityDiscord.putOutOfTune(p(), 60)); check(3, "discord turned it off", () -> !superSpeed(p()).isEnabled());
        run(1, () -> new lucraft.mods.lucraftcore.superpowers.abilitybar.SuperpowerAbilityBarEntry(superSpeed(mc().player)).onButtonPress()); check(8, "key press does nothing while out of tune", () -> !superSpeed(p()).isEnabled());
        run(70, () -> new lucraft.mods.lucraftcore.superpowers.abilitybar.SuperpowerAbilityBarEntry(superSpeed(mc().player)).onButtonPress()); check(8, "key press works again afterwards", () -> superSpeed(p()).isEnabled()); srv(1, () -> superSpeed(p()).setEnabled(false));
        // stands
        srv(5, () -> { int[] xs = {-2, 0, 2}; for (int i = 0; i < 3; i++) { net.minecraft.block.Block b = i == 1 ? ModBlocks.VAULT_SUIT_STAND : ModBlocks.LAB_SUIT_STAND; BlockPos q = new BlockPos(xs[i], 4, 6); w().setBlockState(q, b.getDefaultState()); w().setBlockState(q.up(), b.getDefaultState().withProperty(BlockSuitStand.HALF, BlockSuitStand.Half.UPPER)); }
            NonNullList<ItemStack> d = Outfits.empty(); d.set(0, new ItemStack(Items.DIAMOND_BOOTS)); d.set(1, new ItemStack(Items.DIAMOND_LEGGINGS)); d.set(2, new ItemStack(Items.DIAMOND_CHESTPLATE)); d.set(3, new ItemStack(Items.DIAMOND_HELMET)); stand(0).setOutfit(d); });
        shot(30, "stands");
        srv(1, () -> p().setHeldItem(EnumHand.MAIN_HAND, ring())); check(5, "found a filled suit ring", () -> full(Outfits.fromRing(p().getHeldItemMainhand())));
        run(5, () -> before = hash());
        srv(1, () -> use(new BlockPos(-2, 5, 6))); check(5, "ring put its suit on the stand", () -> full(stand(-2).getOutfit()) && Outfits.fromRing(p().getHeldItemMainhand()).stream().allMatch(ItemStack::isEmpty));
        run(25, () -> System.out.println("CWTEST " + (hash() != before ? "PASS" : "FAIL") + " the suit is drawn on the stand"));
        srv(1, () -> use(new BlockPos(-2, 4, 6))); check(5, "ring took the suit back", () -> full(Outfits.fromRing(p().getHeldItemMainhand())) && stand(-2).getOutfit().stream().allMatch(ItemStack::isEmpty));
        srv(1, () -> { use(new BlockPos(-2, 4, 6)); p().setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); use(new BlockPos(-2, 4, 6)); }); check(5, "took the suit off the stand and wore it", () -> { boolean ok = true; for (EntityEquipmentSlot s : Outfits.SLOTS) ok &= Speedsters.isSuitPiece(worn(s)); return ok; });
        // hood
        run(5, () -> ModNetwork.sendKey(KeyMessage.Key.HOOD)); check(10, "hood down", () -> worn(EntityEquipmentSlot.HEAD).isEmpty() && !worn(EntityEquipmentSlot.CHEST).isEmpty());
        run(5, () -> ModNetwork.sendKey(KeyMessage.Key.HOOD)); check(10, "hood back up", () -> Speedsters.isSuitPiece(worn(EntityEquipmentSlot.HEAD)));
        srv(1, () -> use(new BlockPos(2, 4, 6))); check(5, "swapped the suit onto another stand", () -> full(stand(2).getOutfit()) && worn(EntityEquipmentSlot.CHEST).isEmpty());
        srv(1, () -> w().destroyBlock(new BlockPos(2, 5, 6), true)); check(5, "breaking a stand drops it and the suit", () -> { List<EntityItem> l = w().getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(new BlockPos(2, 4, 6)).grow(3)); return w().isAirBlock(new BlockPos(2, 4, 6)) && l.size() == 5; });
        cmd("kill @e[type=item]");
        // blur
        run(5, () -> mc().gameSettings.thirdPersonView = 2); run(5, () -> ModNetwork.sendKey(KeyMessage.Key.BLUR)); shot(10, "blur"); run(1, () -> ModNetwork.sendKey(KeyMessage.Key.BLUR)); shot(10, "no_blur"); run(1, () -> mc().gameSettings.thirdPersonView = 0);
        // phasing
        srv(5, () -> { p().setFire(10); p().setArrowCountInEntity(3); hold(true); }); check(3, "phasing is seen by the addon", () -> Speedsters.isPhasing(p()));
        check(1, "shook off fire and arrows", () -> !p().isBurning() && p().getArrowCountInEntity() == 0);
        srv(1, () -> { hold(true); zombie = new EntityZombie(w()); zombie.setPosition(2.5, 4, 1.5); zombie.setNoAI(true); zombie.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET)); w().spawnEntity(zombie); p().attackTargetEntityWithCurrentItem(zombie); System.out.println("CWTEST zombie health " + zombie.getHealth()); });
        check(1, "phase strike ignores armour", () -> zombie.getHealth() <= 6.1f);
        srv(1, () -> { w().setBlockState(new BlockPos(0, 5, 2), Blocks.STONE.getDefaultState()); w().setBlockState(new BlockPos(0, 5, 3), Blocks.LEVER.getDefaultState().withProperty(net.minecraft.block.BlockLever.FACING, net.minecraft.block.BlockLever.EnumOrientation.SOUTH)); p().connection.setPlayerLocation(.5, 4, .5, 0, 0); hold(true);
            net.minecraftforge.common.ForgeHooks.onRightClickBlock(p(), EnumHand.MAIN_HAND, new BlockPos(0, 5, 2), EnumFacing.NORTH, new Vec3d(.5, 5.62, 2)); });
        check(1, "reached the lever behind a wall", () -> w().getBlockState(new BlockPos(0, 5, 3)).getValue(net.minecraft.block.BlockLever.POWERED));
        srv(1, () -> hold(false)); check(3, "phasing off", () -> !Speedsters.isPhasing(p()));
        // glass
        srv(1, () -> { w().setBlockToAir(new BlockPos(0, 5, 3)); w().setBlockToAir(new BlockPos(0, 5, 2)); for (BlockPos q : BlockPos.getAllInBox(-1, 4, -6, 1, 7, -6)) w().setBlockState(q, Blocks.SAND.getDefaultState()); p().connection.setPlayerLocation(.5, 4, .5, 180, 0);
            });
        srv(10, () -> { p().rotationYaw = 180; p().rotationPitch = 0; for (Ability a : Ability.getAbilities(p())) if (a instanceof AbilityLightningThrow) System.out.println("CWTEST threw " + a.action()); });
        check(30, "lightning made glass", () -> w().getBlockState(new BlockPos(0, 5, -6)).getBlock() == Blocks.GLASS);
        // train, with rubble across the track
        srv(1, () -> { for (int x = 20; x < 60; x++) w().setBlockState(new BlockPos(x, 4, 20), Blocks.RAIL.getDefaultState().withProperty(net.minecraft.block.BlockRail.SHAPE, net.minecraft.block.BlockRailBase.EnumRailDirection.EAST_WEST));
            for (int x = 34; x < 37; x++) for (int y = 4; y < 7; y++) w().setBlockState(new BlockPos(x, y, 20), Blocks.STONE.getDefaultState());
            p().connection.setPlayerLocation(27, 4, 21.5, 0, 0); });
        srv(20, () -> { for (int i = 0; i < 4; i++) { EntityMinecart c = new EntityMinecartEmpty(w(), 27.5 - i * 1.3, 4.1, 20.5); w().spawnEntity(c); carts.add(c); } p().startRiding(carts.get(0), true); hold(true); });
        for (int i = 0; i < 40; i++) srv(1, () -> { hold(true); for (EntityMinecart c : carts) if (c.motionX < .4) c.motionX = .4; });
        check(1, "the train went through the rubble", () -> { StringBuilder s = new StringBuilder("CWTEST carts"); boolean ok = true; for (EntityMinecart c : carts) { s.append(String.format(" %.1f/%.2f", c.posX, c.posY)); ok &= c.posX > 37 && c.posY > 3.9; } System.out.println(s); return ok && p().getHealth() >= p().getMaxHealth() - .1; });
        srv(1, () -> { hold(false); p().dismountRidingEntity(); });
        run(10, () -> { System.out.println("CWTEST DONE"); mc().shutdown(); });
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!created && mc().currentScreen instanceof GuiMainMenu && ++titleTicks > 40) {
            created = true; WorldSettings s = new WorldSettings(1, GameType.CREATIVE, false, false, WorldType.FLAT); s.enableCommands(); mc().launchIntegratedServer("cwtest", "cwtest", s); return;
        }
        if (mc().player == null || mc().world == null) return;
        if (t < 0) { t = 0; plan(); }
        List<Runnable> now = PLAN.get(++t);
        if (now != null) for (Runnable r : now) try { r.run(); } catch (Throwable x) { System.out.println("CWTEST FAIL exception at " + t + " " + x); x.printStackTrace(System.out); }
    }
}
