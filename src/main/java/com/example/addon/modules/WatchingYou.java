package com.example.addon.modules;

import com.example.addon.Addon;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3x2fStack;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * VISUAL ONLY. Không gửi packet nào lên server, người khác không thấy gì cả.
 *
 * Cách dùng: gán phím cho module này trong GUI của Meteor. Bấm phím -> module bật,
 * chạy hiệu ứng một lần rồi tự tắt. Bấm phím lần nữa khi đang chạy = huỷ hiệu ứng.
 */
public class WatchingYou extends Module {
    public enum Mode {
        LookingAt,
        Nearest,
        Name
    }

    private final SettingGroup sgTarget = settings.createGroup("Target");
    private final SettingGroup sgEffect = settings.createGroup("Effect");
    private final SettingGroup sgText = settings.createGroup("Text");

    // ---------- Target ----------
    private final Setting<Mode> mode = sgTarget.add(new EnumSetting.Builder<Mode>()
        .name("target")
        .description("LookingAt: người đang nhắm tới (không có thì lấy người gần nhất). Nearest: gần nhất. Name: theo tên.")
        .defaultValue(Mode.LookingAt)
        .build()
    );

    private final Setting<String> playerName = sgTarget.add(new StringSetting.Builder()
        .name("player-name")
        .description("Tên người chơi (phải đang ở trong tầm tải của bạn). Điền tên của chính bạn để test một mình.")
        .defaultValue("")
        .visible(() -> mode.get() == Mode.Name)
        .build()
    );

    private final Setting<Double> range = sgTarget.add(new DoubleSetting.Builder()
        .name("range")
        .description("Khoảng cách tối đa để chọn người chơi.")
        .defaultValue(64)
        .min(4)
        .max(256)
        .sliderMin(4)
        .sliderMax(128)
        .build()
    );

    // ---------- Effect ----------
    private final Setting<Boolean> guardian = sgEffect.add(new BoolSetting.Builder()
        .name("elder-guardian")
        .description("Hiện con Elder Guardian bật lên giữa màn hình (giống bị dính lời nguyền).")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> sound = sgEffect.add(new BoolSetting.Builder()
        .name("sound")
        .description("Phát âm thanh lời nguyền của Elder Guardian.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> volume = sgEffect.add(new DoubleSetting.Builder()
        .name("volume")
        .description("Âm lượng (còn phụ thuộc thanh Hostile Creatures trong Music & Sounds).")
        .defaultValue(1)
        .min(0)
        .max(2)
        .sliderMin(0)
        .sliderMax(2)
        .visible(sound::get)
        .build()
    );

    private final Setting<Double> duration = sgEffect.add(new DoubleSetting.Builder()
        .name("duration")
        .description("Tổng thời gian hiển thị (giây).")
        .defaultValue(4)
        .min(1.5)
        .max(10)
        .sliderMin(1.5)
        .sliderMax(10)
        .build()
    );

    private final Setting<Boolean> tint = sgEffect.add(new BoolSetting.Builder()
        .name("tint")
        .description("Phủ một lớp xám lên màn hình.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> tintColor = sgEffect.add(new ColorSetting.Builder()
        .name("tint-color")
        .description("Màu và độ đậm của lớp phủ.")
        .defaultValue(new SettingColor(110, 110, 110, 150))
        .visible(tint::get)
        .build()
    );

    private final Setting<Boolean> glitch = sgEffect.add(new BoolSetting.Builder()
        .name("glitch")
        .description("Chữ giật nhẹ như bị nhiễu.")
        .defaultValue(true)
        .build()
    );

    // ---------- Text ----------
    private final Setting<Boolean> showHead = sgText.add(new BoolSetting.Builder()
        .name("show-head")
        .description("Hiện avatar đầu của người bị chọn phía trên tên.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> headSize = sgText.add(new IntSetting.Builder()
        .name("head-size")
        .description("Kích thước đầu (pixel).")
        .defaultValue(48)
        .min(16)
        .max(160)
        .sliderMin(16)
        .sliderMax(128)
        .visible(showHead::get)
        .build()
    );

    private final Setting<Double> nameScale = sgText.add(new DoubleSetting.Builder()
        .name("name-scale")
        .description("Độ to của tên.")
        .defaultValue(6)
        .min(2)
        .max(12)
        .sliderMin(2)
        .sliderMax(10)
        .build()
    );

    private final Setting<SettingColor> nameColor = sgText.add(new ColorSetting.Builder()
        .name("name-color")
        .description("Màu của tên.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build()
    );

    private final Setting<String> subtitle = sgText.add(new StringSetting.Builder()
        .name("subtitle")
        .description("Dòng chữ nhỏ bên dưới tên.")
        .defaultValue("WATCHING YOU")
        .build()
    );

    private final Setting<Double> subtitleScale = sgText.add(new DoubleSetting.Builder()
        .name("subtitle-scale")
        .description("Độ to của dòng chữ nhỏ.")
        .defaultValue(2)
        .min(1)
        .max(6)
        .sliderMin(1)
        .sliderMax(5)
        .build()
    );

    private final Setting<SettingColor> subtitleColor = sgText.add(new ColorSetting.Builder()
        .name("subtitle-color")
        .description("Màu của dòng chữ nhỏ.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build()
    );

    private final Setting<Double> textDelay = sgText.add(new DoubleSetting.Builder()
        .name("text-delay")
        .description("Chờ bao lâu (giây) sau tiếng động thì chữ mới hiện ra.")
        .defaultValue(0.6)
        .min(0)
        .max(3)
        .sliderMin(0)
        .sliderMax(3)
        .build()
    );

    // ---------- State ----------
    private boolean running;
    private long startMs;
    private long endMs;
    private String targetName = "";
    private SkinTextures targetSkin;

    public WatchingYou() {
        super(Addon.CATEGORY, "watching-you", "Visual only: hiện đầu + tên người chơi kèm hiệu ứng Elder Guardian curse và chữ WATCHING YOU.");
        chatFeedback = false; // khỏi spam "toggled on/off" mỗi lần bấm
    }

    @Override
    public void onActivate() {
        running = false;
        if (mc.player == null || mc.world == null) return; // onTick sẽ tự tắt

        PlayerEntity target = findTarget();
        if (target == null) {
            error("Không tìm thấy người chơi nào phù hợp.");
            return; // onTick sẽ tự tắt
        }

        targetName = target.getName().getString();
        targetSkin = getSkin(target);

        startMs = System.currentTimeMillis();
        endMs = startMs + (long) (duration.get() * 1000);
        running = true;

        playCurse();
    }

    @Override
    public void onDeactivate() {
        running = false;
        targetSkin = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!running || System.currentTimeMillis() >= endMs) toggle();
    }

    // ------------------------------------------------------------------
    // Hiệu ứng Elder Guardian (hoàn toàn phía client, giống code vanilla khi bị nguyền)
    // ------------------------------------------------------------------
    private void playCurse() {
        if (mc.player == null || mc.world == null) return;

        if (guardian.get()) {
            // Nếu IDE báo lỗi tên hàm này, thử đổi thành mc.world.addParticle(...)
            mc.world.addParticleClient(ParticleTypes.ELDER_GUARDIAN, mc.player.getX(), mc.player.getY(), mc.player.getZ(), 0, 0, 0);
        }

        if (sound.get()) {
            mc.world.playSound(mc.player, mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, volume.get().floatValue(), 1.0f);
        }
    }

    // ------------------------------------------------------------------
    // Vẽ lớp phủ + đầu + tên + WATCHING YOU
    // ------------------------------------------------------------------
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!running || mc.player == null) return;

        long now = System.currentTimeMillis();
        double t = (now - startMs) / 1000.0;
        double total = duration.get();
        if (t < 0 || t > total) return;

        // fade-in 0.25s, fade-out 0.8s cuối
        double fadeOutTime = 0.8;
        double out = t > total - fadeOutTime ? Math.max(0, (total - t) / fadeOutTime) : 1;
        double overlayAlpha = Math.min(1, t / 0.25) * out;

        double textIn = clamp01((t - textDelay.get()) / 0.2);
        double textAlpha = textIn * out;

        DrawContext ctx = event.drawContext;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        if (tint.get()) {
            SettingColor c = tintColor.get();
            ctx.fill(0, 0, w, h, argb((int) (c.a * overlayAlpha), c.r, c.g, c.b));
        }

        if (textAlpha <= 0.02) return;

        TextRenderer tr = mc.textRenderer;

        // hiệu ứng "bật" chữ to lên rồi thu về
        float pop = (float) (1 + 0.3 * (1 - textIn));
        float ns = nameScale.get().floatValue() * pop;
        float ss = subtitleScale.get().floatValue() * pop;

        // giật nhẹ
        float jx = 0, jy = 0;
        if (glitch.get()) {
            long k = now / 60;
            if (k % 9 == 0) {
                jx = (float) ((k * 7) % 5 - 2);
                jy = (float) ((k * 3) % 3 - 1);
            }
        }

        boolean drawHead = showHead.get() && targetSkin != null;
        float headH = drawHead ? headSize.get() : 0;
        float gapHead = drawHead ? 10 : 0;
        float nameH = 9 * ns;
        float gapSub = 8;
        float subH = 9 * ss;

        float blockH = headH + gapHead + nameH + gapSub + subH;
        float top = h / 2f - blockH / 2f;

        // --- đầu ---
        if (drawHead && textAlpha > 0.5) {
            int size = headSize.get();
            PlayerSkinDrawer.draw(ctx, targetSkin, Math.round(w / 2f - size / 2f + jx), Math.round(top + jy), size);
        }

        // --- tên (in đậm + phóng to cho ra kiểu pixel) ---
        Text nameText = Text.literal(targetName).formatted(Formatting.BOLD);
        SettingColor nc = nameColor.get();
        Matrix3x2fStack m = ctx.getMatrices();

        m.pushMatrix();
        m.translate(w / 2f + jx, top + headH + gapHead + jy);
        m.scale(ns, ns);
        ctx.drawText(tr, nameText, -tr.getWidth(nameText) / 2, 0, argb((int) (nc.a * textAlpha), nc.r, nc.g, nc.b), true);
        m.popMatrix();

        // --- WATCHING YOU (chữ cách đều) ---
        String sub = subtitle.get().toUpperCase();
        if (!sub.isEmpty()) {
            SettingColor sc = subtitleColor.get();
            int spacing = 2;

            int subWidth = 0;
            for (int i = 0; i < sub.length(); i++) subWidth += tr.getWidth(String.valueOf(sub.charAt(i))) + spacing;
            subWidth -= spacing;

            m.pushMatrix();
            m.translate(w / 2f + jx, top + headH + gapHead + nameH + gapSub + jy);
            m.scale(ss, ss);

            int x = -subWidth / 2;
            int color = argb((int) (sc.a * textAlpha), sc.r, sc.g, sc.b);
            for (int i = 0; i < sub.length(); i++) {
                String ch = String.valueOf(sub.charAt(i));
                ctx.drawText(tr, ch, x, 0, color, true);
                x += tr.getWidth(ch) + spacing;
            }
            m.popMatrix();
        }
    }

    // ------------------------------------------------------------------
    // Chọn mục tiêu
    // ------------------------------------------------------------------
    private PlayerEntity findTarget() {
        double maxRange = range.get();

        if (mode.get() == Mode.Name) {
            String wanted = playerName.get().trim();
            if (wanted.isEmpty()) return null;
            for (PlayerEntity p : mc.world.getPlayers()) { // cho phép cả chính mình để test
                if (p.getName().getString().equalsIgnoreCase(wanted)) return p;
            }
            return null;
        }

        if (mode.get() == Mode.LookingAt) {
            PlayerEntity looked = lookedAt(maxRange);
            if (looked != null) return looked;
        }

        return nearest(maxRange);
    }

    private PlayerEntity lookedAt(double maxRange) {
        Vec3d eye = mc.player.getEyePos();
        Vec3d look = mc.player.getRotationVec(1f);

        PlayerEntity best = null;
        double bestDot = Math.cos(Math.toRadians(8)); // hình nón 8 độ quanh tâm ngắm

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;

            Vec3d to = p.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > maxRange) continue;

            double dot = to.normalize().dotProduct(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = p;
            }
        }
        return best;
    }

    private PlayerEntity nearest(double maxRange) {
        PlayerEntity best = null;
        double bestDist = maxRange;

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double d = mc.player.distanceTo(p);
            if (d <= bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private SkinTextures getSkin(PlayerEntity p) {
        PlayerListEntry entry = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(p.getUuid()) : null;
        return entry != null ? entry.getSkinTextures() : DefaultSkinHelper.getSkinTextures(p.getUuid());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static int argb(int a, int r, int g, int b) {
        a = Math.max(0, Math.min(255, a));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
