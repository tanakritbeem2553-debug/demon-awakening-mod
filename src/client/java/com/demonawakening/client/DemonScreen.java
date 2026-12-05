package com.demonawakening.client;

import com.demonawakening.DemonAwakening;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** หน้าต่างระบบสไตล์อนิเมะ + ดวงตาปีศาจ
 *  angry=false : "เจ้าจงยืมพลังข้าซะ" + ปุ่มยอมรับ/ไม่ยอมรับ
 *  angry=true  : "ข้าจะยึดร่างกายนี้ให้ได้" (หลังกดไม่ยอมรับ) */
public class DemonScreen extends Screen {
	private static final Identifier EYE = new Identifier(DemonAwakening.MOD_ID, "textures/gui/eye_big.png");
	private static final Identifier EYE_ANGRY = new Identifier(DemonAwakening.MOD_ID, "textures/gui/eye_angry.png");

	private final boolean angry;
	private int age;

	public DemonScreen(boolean angry) {
		super(Text.literal("Demon"));
		this.angry = angry;
	}

	@Override
	protected void init() {
		int cx = width / 2;
		int by = height / 2 + 62;
		if (!angry) {
			addDrawableChild(ButtonWidget.builder(Text.literal("ยอมรับ").formatted(Formatting.GREEN, Formatting.BOLD), b -> answer(true))
				.dimensions(cx - 110, by, 100, 24).build());
			addDrawableChild(ButtonWidget.builder(Text.literal("ไม่ยอมรับ").formatted(Formatting.RED, Formatting.BOLD), b -> answer(false))
				.dimensions(cx + 10, by, 100, 24).build());
		} else {
			addDrawableChild(ButtonWidget.builder(Text.literal("ปิด").formatted(Formatting.GRAY), b -> close())
				.dimensions(cx - 50, by, 100, 24).build());
		}
	}

	private void answer(boolean yes) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBoolean(yes);
		ClientPlayNetworking.send(DemonAwakening.C2S_ANSWER, buf);
		if (yes) close(); else client.setScreen(new DemonScreen(true));
	}

	@Override public void tick() { age++; }
	@Override public boolean shouldPause() { return false; }
	@Override public boolean shouldCloseOnEsc() { return angry; }

	private void outline(DrawContext c, int x1, int y1, int x2, int y2, int col) {
		c.fill(x1, y1, x2, y1 + 1, col); c.fill(x1, y2 - 1, x2, y2, col);
		c.fill(x1, y1, x1 + 1, y2, col); c.fill(x2 - 1, y1, x2, y2, col);
	}

	private void bigText(DrawContext c, String s, int cx, int y, float sc, int color) {
		MatrixStack m = c.getMatrices();
		m.push(); m.translate(cx, y, 0); m.scale(sc, sc, 1f);
		c.drawCenteredTextWithShadow(textRenderer, Text.literal(s), 0, 0, color);
		m.pop();
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		float t = age + delta;
		ctx.fill(0, 0, width, height, angry ? 0xCC2A0000 : 0xB8160000);
		for (int y = 0; y < height; y += 4) ctx.fill(0, y, width, y + 1, 0x22000000);   // scanline

		int pw = 290, ph = 210;
		int px = (width - pw) / 2, py = (height - ph) / 2 - 10;
		int cx = width / 2;

		MatrixStack m = ctx.getMatrices();
		m.push();
		if (angry) m.translate((float) Math.sin(t * 2.7f) * 2f, (float) Math.cos(t * 3.1f) * 1.5f, 0);

		// กรอบหน้าต่างระบบ
		ctx.fill(px - 4, py - 4, px + pw + 4, py + ph + 4, 0xFF4A0000);
		ctx.fill(px, py, px + pw, py + ph, 0xF2070000);
		outline(ctx, px, py, px + pw, py + ph, 0xFFD01010);
		outline(ctx, px + 5, py + 5, px + pw - 5, py + ph - 5, 0xFF701010);
		ctx.fill(px + 5, py + 5, px + pw - 5, py + 21, 0xFF5A0000);
		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(angry ? "[ !! คำเตือนจากระบบ !! ]" : "[ ระบบ : SYSTEM ]"), cx, py + 9, 0xFFFF5050);
		for (int i = 0; i < 4; i++) {   // มุมประดับ
			int ax = (i % 2 == 0) ? px - 8 : px + pw + 2, ay = (i < 2) ? py - 8 : py + ph + 2;
			ctx.fill(ax, ay, ax + 6, ay + 6, 0xFFD01010);
		}

		// ดวงตาปีศาจ (เต้นเป็นจังหวะ)
		float s = angry ? 1.05f + 0.10f * (float) Math.sin(t * 0.45f) : 1f + 0.06f * (float) Math.sin(t * 0.2f);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		m.push();
		m.translate(cx, py + 78, 0);
		m.scale(s, s, 1f);
		ctx.drawTexture(angry ? EYE_ANGRY : EYE, -64, -64, 128, 128, 0, 0, 256, 256, 256, 256);
		m.pop();
		RenderSystem.disableBlend();

		// ข้อความ
		if (angry) {
			int col = (((int) t / 3) % 2 == 0) ? 0xFFFF2020 : 0xFFB00000;
			bigText(ctx, "ข้าจะยึดร่างกายนี้ให้ได้", cx, py + 150, 1.6f, col);
		} else {
			bigText(ctx, "เจ้าจงยืมพลังข้าซะ", cx, py + 150, 1.9f, 0xFFFF3030);
			ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("— ยอมรับหรือไม่? —"), cx, py + 172, 0xFF999999);
		}
		m.pop();

		super.render(ctx, mouseX, mouseY, delta);   // ปุ่ม (ไม่สั่นตามหน้าต่าง)
	}
}
