package com.demonawakening.client;

import com.demonawakening.DemonAwakening;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** ฝั่งไคลเอนต์: รับแพ็กเก็ต, วาด HUD, สร้างเอฟเฟกต์ */
public class DemonAwakeningClient implements ClientModInitializer {

	public static class Hand {
		public final Vec3d pos; public final float yaw; public int age;
		Hand(Vec3d pos, float yaw) { this.pos = pos; this.yaw = yaw; }
	}

	public static final Set<UUID> ACTIVE = new HashSet<>();   // ผู้เล่นที่พลังกำลังทำงาน
	public static final List<Hand> HANDS = new ArrayList<>();
	public static final int HAND_LIFETIME = 100;              // 5 วินาที
	static boolean contract;   // ยอมรับสัญญาแล้ว (แสดงกล่องนับ)
	static int kills;
	static int flashTicks;
	static int tickCount;
	private static final Random RNG = new Random();

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(DemonAwakening.S2C_PROMPT, (client, handler, buf, sender) ->
			client.execute(() -> client.setScreen(new DemonScreen(false))));

		ClientPlayNetworking.registerGlobalReceiver(DemonAwakening.S2C_STATE, (client, handler, buf, sender) -> {
			UUID u = buf.readUuid(); boolean on = buf.readBoolean();
			client.execute(() -> { if (on) ACTIVE.add(u); else ACTIVE.remove(u); });
		});

		ClientPlayNetworking.registerGlobalReceiver(DemonAwakening.S2C_SELF, (client, handler, buf, sender) -> {
			boolean acc = buf.readBoolean(); int k = buf.readInt(); boolean killedNow = buf.readBoolean();
			client.execute(() -> { contract = acc; kills = k; if (killedNow) flashTicks = 30; });
		});

		ClientPlayNetworking.registerGlobalReceiver(DemonAwakening.S2C_HAND, (client, handler, buf, sender) -> {
			double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
			client.execute(() -> HANDS.add(new Hand(new Vec3d(x, y, z), RNG.nextFloat() * 6.2831f)));
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ACTIVE.clear(); HANDS.clear(); contract = false; kills = 0; flashTicks = 0;
		});

		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		HudRenderCallback.EVENT.register(DemonAwakeningClient::renderHud);
		WorldRenderEvents.AFTER_ENTITIES.register(DemonEffects::renderEyes);
	}

	private void tick(MinecraftClient mc) {
		ClientWorld world = mc.world;
		if (world == null) return;
		tickCount++;
		if (flashTicks > 0) flashTicks--;

		for (UUID id : ACTIVE) {
			PlayerEntity p = world.getPlayerByUuid(id);
			if (p != null) DemonEffects.aura(world, p, tickCount);
		}
		for (Iterator<Hand> it = HANDS.iterator(); it.hasNext(); ) {
			Hand h = it.next();
			h.age++;
			if (h.age >= HAND_LIFETIME) { it.remove(); continue; }
			DemonEffects.hand(world, h);
		}
	}

	// ---------------- HUD ----------------
	private static final String[] WORDS = {"ฆ่าอีก", "เลือด", "ฆ่า", "และฆ่าอีก"};
	private static final float[][] WORD_POS = {{0.16f, 0.28f}, {0.84f, 0.46f}, {0.20f, 0.72f}, {0.78f, 0.84f}};

	private static void renderHud(DrawContext ctx, float tickDelta) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientPlayerEntity player = mc.player;
		if (player == null || mc.options.hudHidden || !contract) return;
		TextRenderer tr = mc.textRenderer;
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();

		// กล่องนับมอนสเตอร์มุมขวาบน
		int bw = 140, bh = 36, x = w - bw - 6, y = 6;
		int shown = Math.min(kills, DemonAwakening.KILL_GOAL);
		ctx.fill(x - 2, y - 2, x + bw + 2, y + bh + 2, 0xFF5A0000);
		ctx.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, 0xFFB00000);
		ctx.fill(x, y, x + bw, y + bh, 0xDD0C0000);
		ctx.drawCenteredTextWithShadow(tr, Text.literal("ฆ่าไปแล้ว: " + shown + " / " + DemonAwakening.KILL_GOAL), x + bw / 2, y + 9, 0xFFFF3030);
		int barX = x + 8, barW = bw - 16;
		ctx.fill(barX, y + bh - 12, barX + barW, y + bh - 6, 0xFF2A0000);
		ctx.fill(barX, y + bh - 12, barX + barW * shown / DemonAwakening.KILL_GOAL, y + bh - 6, 0xFFC00000);

		// ข้อความสั่น/กระพริบรอบจอเมื่อฆ่ามอนสเตอร์
		if (flashTicks > 0) {
			float a = Math.min(1f, flashTicks / 10f);
			int alpha = (int) (a * 255);
			int red = (alpha << 24) | 0x8B0000;
			int black = (alpha << 24);
			int edge = ((int) (a * 90) << 24) | 0x8B0000;
			ctx.fill(0, 0, w, 8, edge); ctx.fill(0, h - 8, w, h, edge);
			ctx.fill(0, 0, 8, h, edge); ctx.fill(w - 8, 0, w, h, edge);

			for (int i = 0; i < WORDS.length; i++) {
				if (((flashTicks + i) / 2) % 2 != 0) continue;     // กระพริบ
				float sx = (RNG.nextFloat() - 0.5f) * 8f, sy = (RNG.nextFloat() - 0.5f) * 8f;   // สั่น
				float sc = 3.0f;
				int tw = tr.getWidth(WORDS[i]);
				ctx.getMatrices().push();
				ctx.getMatrices().translate(w * WORD_POS[i][0] + sx, h * WORD_POS[i][1] + sy, 0);
				ctx.getMatrices().scale(sc, sc, 1f);
				float ox = -tw / 2f, oy = -4f;
				for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++)
					if (dx != 0 || dy != 0) ctx.drawText(tr, WORDS[i], (int) (ox + dx), (int) (oy + dy), black, false);
				ctx.drawText(tr, WORDS[i], (int) ox, (int) oy, red, false);
				ctx.getMatrices().pop();
			}
		}
	}
}
