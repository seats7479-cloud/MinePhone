package com.minephone;

import com.minephone.client.MinePhoneClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("minephone")
public class MinePhone {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "minephone");
    public static final RegistryObject<Item> PHONE =
            ITEMS.register("phone", () -> new PhoneItem(new Item.Settings().maxDamage(100)));
    public static Runnable opener = () -> {};

    public MinePhone() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::tabs);
        if (FMLEnvironment.dist == Dist.CLIENT) MinePhoneClient.init();
    }

    private void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ItemGroups.TOOLS) event.accept(PHONE);
    }
}
