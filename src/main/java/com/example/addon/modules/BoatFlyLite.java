package com.example.addon.modules;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.util.math.Vec3d;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class BoatFlyLite extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Double> speed = sg.add(new DoubleSetting.Builder()
        .name("speed")
        .description("Tốc độ ngang của thuyền, block/tick (1 = 20 block/giây).")
        .defaultValue(0.8)
        .min(0.05)
        .sliderMax(3)
        .build()
    );

    private final Setting<Double> verticalSpeed = sg.add(new DoubleSetting.Builder()
        .name("vertical-speed")
        .description("Tốc độ lên/xuống của thuyền, block/tick. Space = lên, Shift = xuống.")
        .defaultValue(0.3)
        .min(0.05)
        .sliderMax(3)
        .build()
    );

    public BoatFlyLite() {
        super(Categories.Movement, "boat-fly-lite", "Ngồi thuyền rồi bay: WASD đi ngang, Space lên, Shift xuống.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || !(mc.player.getVehicle() instanceof AbstractBoatEntity boat)) return;

        boat.setYaw(mc.player.getYaw()); // thuyền quay theo hướng nhìn
        Vec3d h = FlightLite.wasd(speed.get());
        // shortcut: gravity vẫn kéo thuyền chìm chậm khi đứng yên, thêm setNoGravity nếu muốn hover thật
        boat.setVelocity(h.x, FlightLite.vertical(verticalSpeed.get()), h.z);
    }
}
