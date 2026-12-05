package com.demonawakening;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** ฝั่งเซิร์ฟเวอร์ (รวมถึง Singleplayer): ตรวจเลือด, ให้พลัง, นับการฆ่า */
public class DemonAwakening implements ModInitializer {
	public static final String MOD_ID = "demon_awakening";

	// แพ็กเก็ต
	public static final Identifier S2C_PROMPT = new Identifier(MOD_ID, "prompt");   // เปิดหน้าต่างปีศาจ
	public static final Identifier S2C_STATE  = new Identifier(MOD_ID, "state");    // uuid + active (ส่งให้ทุกคน)
	public static final Identifier S2C_SELF   = new Identifier(MOD_ID, "self");     // accepted, kills, killedNow
	public static final Identifier S2C_HAND   = new Identifier(MOD_ID, "hand");     // x,y,z มือปีศาจ
	public static final Identifier C2S_ANSWER = new Identifier(MOD_ID, "answer");   // ยอมรับ/ไม่ยอมรับ

	// ===== ค่าปรับแต่ง =====
	public static final float LOW_HEALTH = 2.0f;          // 1 หัวใจ = 2 HP
	public static final int   KILL_GOAL = 66;
	public static final double SPEED_BONUS = 0.6;         // +60% ความเร็ว
	public static final double ATTACK_BONUS = 10.0;       // +10 ดาเมจ (5 หัวใจ)
	public static final int   PROTECT_TICKS = 100;        // กันตายระหว่างตัดสินใจ 5 วินาที (ใส่ 0 เพื่อปิด)

	private static final UUID SPEED_ID  = UUID.fromString("5b0d6e0e-1c0a-4d3a-9f6e-d3a10e000001");
	private static final UUID ATTACK_ID = UUID.fromString("5b0d6e0e-1c0a-4d3a-9f6e-d3a10e000002");

	private static class St {
		boolean accepted;   // ยอมรับสัญญาแล้ว (ในชีวิตนี้)
		boolean active;     // พลังกำลังทำงานอยู่ (เลือด <= 1 หัวใจ)
		boolean armed = true; // พร้อมเด้งหน้าต่าง (รีเซ็ตเมื่อเลือด > 1 หัวใจ)
		boolean waiting;    // กำลังรอคำตอบ
		int kills;
	}
	private static final Map<UUID, St> STATES = new HashMap<>();
	private static St st(ServerPlayerEntity p) { return STATES.computeIfAbsent(p.getUuid(), k -> new St()); }

	@Override
	public void onInitialize() {
		ServerPlayNetworking.registerGlobalReceiver(C2S_ANSWER, (server, player, handler, buf, sender) -> {
			boolean yes = buf.readBoolean();
			server.execute(() -> {
				St s = st(player);
				if (!s.waiting) return;
				s.waiting = false;
				if (yes && player.isAlive()) {
					s.accepted = true;
					s.kills = 0;
					sendSelf(player, s, false);
				}
			});
		});

		ServerTickEvents.END_SERVER_TICK.register(this::tick);

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayerEntity p) { resetPlayer(p); return; }
			if (!(entity instanceof Monster)) return;
			if (!(source.getAttacker() instanceof ServerPlayerEntity killer)) return;
			St s = st(killer);
			if (!s.accepted || !s.active) return;
			s.kills++;
			sendSelf(killer, s, true);
			if (s.kills >= KILL_GOAL) {      // ครบ 66 → มือปีศาจงอกจากศพ
				PacketByteBuf b = PacketByteBufs.create();
				b.writeDouble(entity.getX()); b.writeDouble(entity.getY()); b.writeDouble(entity.getZ());
				for (ServerPlayerEntity o : killer.getServer().getPlayerManager().getPlayerList())
					ServerPlayNetworking.send(o, S2C_HAND, b);
			}
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			for (ServerPlayerEntity o : server.getPlayerManager().getPlayerList()) {
				St s = STATES.get(o.getUuid());
				if (s != null && s.active) sendState(handler.player, o.getUuid(), true);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			resetPlayer(handler.player);
			STATES.remove(handler.player.getUuid());
		});
	}

	private void tick(MinecraftServer server) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			St s = st(p);
			boolean low = p.isAlive() && p.getHealth() <= LOW_HEALTH;

			if (!low) s.armed = true;

			if (s.accepted) {
				if (low != s.active) setActive(p, s, low);
			} else if (low && s.armed && !s.waiting) {
				s.armed = false;
				s.waiting = true;
				if (PROTECT_TICKS > 0)
					p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, PROTECT_TICKS, 4, false, false));
				ServerPlayNetworking.send(p, S2C_PROMPT, PacketByteBufs.create());
			}
		}
	}

	private void setActive(ServerPlayerEntity p, St s, boolean on) {
		s.active = on;
		EntityAttributeInstance spd = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		EntityAttributeInstance atk = p.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
		if (spd != null) spd.removeModifier(SPEED_ID);
		if (atk != null) atk.removeModifier(ATTACK_ID);
		if (on) {
			if (spd != null) spd.addTemporaryModifier(new EntityAttributeModifier(SPEED_ID, "demon_speed", SPEED_BONUS, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
			if (atk != null) atk.addTemporaryModifier(new EntityAttributeModifier(ATTACK_ID, "demon_attack", ATTACK_BONUS, EntityAttributeModifier.Operation.ADDITION));
		}
		for (ServerPlayerEntity o : p.getServer().getPlayerManager().getPlayerList())
			sendState(o, p.getUuid(), on);
		sendSelf(p, s, false);
	}

	private void resetPlayer(ServerPlayerEntity p) {
		St s = STATES.get(p.getUuid());
		if (s == null) return;
		if (s.active) setActive(p, s, false);
		s.accepted = false; s.waiting = false; s.armed = true; s.kills = 0;
		sendSelf(p, s, false);
	}

	private static void sendState(ServerPlayerEntity to, UUID who, boolean active) {
		PacketByteBuf b = PacketByteBufs.create();
		b.writeUuid(who); b.writeBoolean(active);
		ServerPlayNetworking.send(to, S2C_STATE, b);
	}

	private static void sendSelf(ServerPlayerEntity p, St s, boolean killedNow) {
		PacketByteBuf b = PacketByteBufs.create();
		b.writeBoolean(s.accepted); b.writeInt(s.kills); b.writeBoolean(killedNow);
		ServerPlayNetworking.send(p, S2C_SELF, b);
	}
}
