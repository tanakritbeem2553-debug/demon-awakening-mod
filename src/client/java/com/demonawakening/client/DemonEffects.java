package com.demonawakening.client;

import com.demonawakening.DemonAwakening;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** เอฟเฟกต์ภาพทั้งหมด: ออร่าดาว 4 แฉก, ควันแดง, ดวงตาเหนือหัว, มือปีศาจ */
public final class DemonEffects {
	private DemonEffects() {}

	private static final Random RNG = new Random();
	private static final DustParticleEffect STAR  = new DustParticleEffect(new Vector3f(0.60f, 0.00f, 0.00f), 1.1f);
	private static final DustParticleEffect MIST  = new DustParticleEffect(new Vector3f(0.85f, 0.06f, 0.06f), 0.6f);
	private static final DustParticleEffect BLOOD = new DustParticleEffect(new Vector3f(0.55f, 0.00f, 0.02f), 1.0f);
	private static final DustParticleEffect BLACK = new DustParticleEffect(new Vector3f(0.06f, 0.00f, 0.00f), 1.2f);

	private static final Identifier EYE_SMALL = new Identifier(DemonAwakening.MOD_ID, "textures/gui/eye_small.png");

	/** ออร่าวงแหวนดาว 4 แฉก (astroid) ที่พื้น + ควัน/ไอแดงวนรอบตัว */
	public static void aura(ClientWorld w, PlayerEntity p, int t) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();

		if (t % 3 == 0) {
			double rot = t * 0.04, cr = Math.cos(rot), sr = Math.sin(rot), R = 1.35;
			int n = 44;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n;
				double c = Math.cos(a), s = Math.sin(a);
				double lx = R * c * c * c, lz = R * s * s * s;        // astroid = ดาว 4 แฉก
				w.addParticle(STAR, px + lx * cr - lz * sr, py + 0.08, pz + lx * sr + lz * cr, 0, 0, 0);
			}
		}

		for (int i = 0; i < 2; i++) {
			double ang = t * 0.25 + i * Math.PI;
			double hgt = ((t * 0.04 + i * 0.5) % 1.0) * p.getHeight();
			double r = 0.75 + 0.15 * Math.sin(t * 0.1 + i);
			w.addParticle(MIST, px + Math.cos(ang) * r, py + hgt, pz + Math.sin(ang) * r, 0, 0.01, 0);
		}
		if (t % 2 == 0) {
			double a = RNG.nextDouble() * Math.PI * 2;
			w.addParticle(MIST, px + Math.cos(a) * 0.9, py + RNG.nextDouble() * p.getHeight(), pz + Math.sin(a) * 0.9, 0, 0.02, 0);
		}
	}

	// ---------- มือปีศาจ (สร้างจากอนุภาค) ----------
	private static final List<float[]> HAND_PTS = buildHand();   // {x, y}

	private static List<float[]> buildHand() {
		List<float[]> l = new ArrayList<>();
		for (float y = 0f; y < 0.6f; y += 0.1f) { l.add(new float[]{-0.05f, y}); l.add(new float[]{0.05f, y}); }       // แขน
		for (float y = 0.6f; y <= 1.0f; y += 0.1f) for (float x = -0.22f; x <= 0.22f; x += 0.11f) l.add(new float[]{x, y}); // ฝ่ามือ
		float[] fx = {-0.18f, -0.06f, 0.06f, 0.18f}, fl = {0.32f, 0.42f, 0.38f, 0.28f};
		for (int f = 0; f < 4; f++)                                                                                       // นิ้ว (ปลายงุ้มเป็นกรงเล็บ)
			for (float k = 0.08f; k <= fl[f]; k += 0.07f) {
				float fr = k / fl[f];
				l.add(new float[]{fx[f] + (f - 1.5f) * 0.05f * fr * fr, 1.0f + k});
			}
		for (float k = 0.08f; k <= 0.32f; k += 0.08f) l.add(new float[]{0.22f + k * 0.8f, 0.72f + k * 0.9f});         // นิ้วโป้ง
		return l;
	}

	public static void hand(ClientWorld w, DemonAwakeningClient.Hand h) {
		float grow = Math.min(1f, h.age / 15f);
		if (h.age > DemonAwakeningClient.HAND_LIFETIME - 10) grow *= (DemonAwakeningClient.HAND_LIFETIME - h.age) / 10f;
		double cy = Math.cos(h.yaw), sy = Math.sin(h.yaw);
		int i = 0;
		for (float[] pt : HAND_PTS) {
			double lx = pt[0] * grow, ly = pt[1] * grow, lz = (RNG.nextDouble() - 0.5) * 0.14;
			w.addParticle((i++ % 2 == 0) ? BLACK : BLOOD,
				h.pos.x + lx * cy - lz * sy + (RNG.nextDouble() - 0.5) * 0.03,
				h.pos.y + ly,
				h.pos.z + lx * sy + lz * cy + (RNG.nextDouble() - 0.5) * 0.03, 0, 0, 0);
		}
		if (h.age < 15) w.addParticle(BLACK, h.pos.x + (RNG.nextDouble() - 0.5) * 0.8, h.pos.y + 0.05, h.pos.z + (RNG.nextDouble() - 0.5) * 0.8, 0, 0.03, 0);
	}

	// ---------- ดวงตาปีศาจลอยเหนือหัว (billboard หันเข้าหากล้องเสมอ) ----------
	public static void renderEyes(WorldRenderContext ctx) {
		if (ctx.world() == null || DemonAwakeningClient.ACTIVE.isEmpty() || ctx.consumers() == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		Camera cam = ctx.camera();
		Vec3d cp = cam.getPos();
		float td = ctx.tickDelta();

		for (UUID id : DemonAwakeningClient.ACTIVE) {
			PlayerEntity p = ctx.world().getPlayerByUuid(id);
			if (p == null) continue;
			if (p == mc.player && !cam.isThirdPerson()) continue;   // มุมมองบุคคลที่ 1 ไม่ต้องวาดบังหน้าจอ

			float time = p.age + td;
			Vec3d pos = p.getLerpedPos(td).add(0, p.getHeight() + 0.8 + 0.08 * Math.sin(time * 0.15), 0);
			float half = 0.45f * (1f + 0.08f * (float) Math.sin(time * 0.3));

			MatrixStack m = ctx.matrixStack();
			m.push();
			m.translate(pos.x - cp.x, pos.y - cp.y, pos.z - cp.z);
			m.multiply(cam.getRotation());
			VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(EYE_SMALL));
			MatrixStack.Entry e = m.peek();
			Matrix4f pm = e.getPositionMatrix();
			Matrix3f nm = e.getNormalMatrix();
			vtx(vc, pm, nm, -half, -half, 1f, 1f);
			vtx(vc, pm, nm, -half,  half, 1f, 0f);
			vtx(vc, pm, nm,  half,  half, 0f, 0f);
			vtx(vc, pm, nm,  half, -half, 0f, 1f);
			m.pop();
		}
	}

	private static void vtx(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float x, float y, float u, float v) {
		vc.vertex(pm, x, y, 0f).color(255, 255, 255, 255).texture(u, v)
			.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nm, 0f, 1f, 0f).next();
	}
}
