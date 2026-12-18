package com.example.addon.modules;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class FlightLite extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Double> speed = sg.add(new DoubleSetting.Builder()
        .name("speed")
        .description("Tốc độ ngang, tính bằng block/tick (1 = 20 block/giây).")
        .defaultValue(0.5)
        .min(0.05)
        .sliderMax(3)
        .build()
    );

    private final Setting<Double> verticalSpeed = sg.add(new DoubleSetting.Builder()
        .name("vertical-speed")
        .description("Tốc độ lên/xuống, block/tick. Space = lên, Shift = xuống.")
        .defaultValue(0.4)
        .min(0.05)
        .sliderMax(3)
        .build()
    );

    public FlightLite() {
        super(Categories.Movement, "flight-lite", "Bay đơn giản: WASD đi ngang, Space lên, Shift xuống.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.player.hasVehicle()) return;

        Vec3d h = wasd(speed.get());
        mc.player.setVelocity(h.x, vertical(verticalSpeed.get()), h.z);
    }

    /** Hướng đi ngang theo WASD, tương đối với hướng nhìn, đã nhân tốc độ. BoatFlyLite dùng chung. */
    static Vec3d wasd(double speed) {
        double f = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        double s = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);
        if (f == 0 && s == 0) return Vec3d.ZERO;

        double yaw = Math.toRadians(mc.player.getYaw());
        double x = -Math.sin(yaw) * f + Math.cos(yaw) * s;
        double z = Math.cos(yaw) * f + Math.sin(yaw) * s;
        double len = Math.sqrt(x * x + z * z);
        return new Vec3d(x / len * speed, 0, z / len * speed);
    }

    static double vertical(double speed) {
        return (mc.options.jumpKey.isPressed() ? speed : 0) - (mc.options.sneakKey.isPressed() ? speed : 0);
    }
}
