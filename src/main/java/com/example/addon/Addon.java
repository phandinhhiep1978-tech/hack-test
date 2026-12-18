package com.example.addon;

import com.example.addon.modules.BoatFlyLite;
import com.example.addon.modules.FlightLite;
import com.example.addon.modules.WatchingYou;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class Addon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("Watching");

    @Override
    public void onInitialize() {
        LOG.info("Initializing Watching You addon");

        Modules.get().add(new WatchingYou());
        Modules.get().add(new FlightLite());
        Modules.get().add(new BoatFlyLite());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.example.addon";
    }

    @Override
    public GithubRepo getRepo() {
        // Đổi thành repo GitHub của bạn (hoặc giữ nguyên như template).
        return new GithubRepo("MeteorDevelopment", "meteor-addon-template");
    }
}
