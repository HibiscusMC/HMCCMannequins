package com.hibiscusmc.hmccmannequins;

import com.hibiscusmc.hmccmannequins.api.HMCCMannequinsAPI;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.CosmeticsHook;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.MannequinMenus;
import com.hibiscusmc.hmccmannequins.mannequin.CosmeticItemBuilder;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinAccess;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinEntityStore;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinEntitySync;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinItems;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinKeys;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinLimits;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinLookup;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinPlacer;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinRegistry;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinRenderer;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinService;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinTypes;
import com.hibiscusmc.hmccmannequins.module.CommandModule;
import com.hibiscusmc.hmccmannequins.module.ConfigModule;
import com.hibiscusmc.hmccmannequins.module.ListenerModule;
import com.hibiscusmc.hmccmannequins.module.ServiceModule;
import com.hibiscusmc.hmccmannequins.service.Service;
import com.hibiscusmc.hmccmannequins.storage.StorageHolder;
import com.hibiscusmc.hmccmannequins.util.Logger;
import com.hibiscusmc.hmccmannequins.util.SchedulerUtil;
import com.hibiscusmc.hmccmannequins.util.TextUtil;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import team.unnamed.inject.Binder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Injector;
import team.unnamed.inject.Module;

import java.util.Set;

public final class HMCCMannequins extends JavaPlugin implements Module {

    @Inject
    private Set<Service> services;

    @Override
    public void onEnable() {
        Injector injector = Injector.create(this);

        injector.injectMembers(this);

        try {
            for (Service service : services) {
                service.start();
            }
        } catch (RuntimeException exception) {
            Logger.error("HMCCMannequins failed to start, disabling it.", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        HMCCMannequinsAPI.instance(injector.getInstance(HMCCMannequinsAPI.class));
    }

    @Override
    public void onDisable() {
        HMCCMannequinsAPI.instance(null);

        if (services == null) {
            return;
        }

        for (Service service : services) {
            try {
                service.stop();
            } catch (RuntimeException exception) {
                Logger.error("Couldn't stop a service", exception);
            }
        }
    }

    @Override
    public void configure(Binder binder) {
        binder.bind(HMCCMannequins.class).toInstance(this);
        binder.bind(JavaPlugin.class).to(HMCCMannequins.class);
        binder.bind(Plugin.class).to(HMCCMannequins.class);

        binder.bind(SchedulerUtil.class).to(SchedulerUtil.class);
        binder.bind(TextUtil.class).to(TextUtil.class);

        binder.install(
                new ServiceModule(),
                new CommandModule(),
                new ListenerModule(),
                new ConfigModule(this)
        );

        binder.bind(StorageHolder.class).to(StorageHolder.class);

        binder.bind(MannequinKeys.class).to(MannequinKeys.class);
        binder.bind(MannequinTypes.class).to(MannequinTypes.class);
        binder.bind(MannequinEntityStore.class).to(MannequinEntityStore.class);
        binder.bind(MannequinRenderer.class).to(MannequinRenderer.class);
        binder.bind(MannequinService.class).to(MannequinService.class);
        binder.bind(MannequinEntitySync.class).to(MannequinEntitySync.class);
        binder.bind(MannequinAccess.class).to(MannequinAccess.class);
        binder.bind(MannequinPlacer.class).to(MannequinPlacer.class);
        binder.bind(MannequinItems.class).to(MannequinItems.class);
        binder.bind(MannequinLimits.class).to(MannequinLimits.class);
        binder.bind(MannequinLookup.class).to(MannequinLookup.class);
        binder.bind(MannequinRegistry.class).to(MannequinRegistry.class);
        binder.bind(CosmeticItemBuilder.class).to(CosmeticItemBuilder.class);

        binder.bind(CosmeticsHook.class).to(CosmeticsHook.class);
        binder.bind(MannequinMenus.class).to(MannequinMenus.class);

        binder.bind(HMCCMannequinsAPI.class).to(HMCCMannequinsAPI.class);
    }
}