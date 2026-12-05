package net.seraphina.ninecun_lingtai.client.screen.lingtai;

import net.minecraft.network.chat.Component;
import net.seraphina.ninecun_lingtai.client.player.ClientAlchemyRecipeManager;
import net.seraphina.ninecun_lingtai.client.player.ClientCultivationInfoManager;
import net.seraphina.ninecun_lingtai.client.player.ClientDaoTitleManager;
import net.seraphina.ninecun_lingtai.client.player.ClientPlayerValueControlManager;
import net.seraphina.ninecun_lingtai.client.player.ClientTechniqueManager;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.page.*;

import java.util.function.Supplier;

public enum LingtaiSection {
    CULTIVATION("cultivation", CultivationInfoPage::new, ClientCultivationInfoManager::beginOpen),
    DAO_TITLE("dao_title", DaoTitlePage::new, ClientDaoTitleManager::beginOpen),
    TECHNIQUES("techniques", TechniqueLibraryPage::new, ClientTechniqueManager::beginOpenLibrary),
    ALCHEMY("alchemy", AlchemyRecipeLibraryPage::new, ClientAlchemyRecipeManager::beginOpenLibrary),
    VALUE_CONTROL("value_control", PlayerValueControlPage::new, ClientPlayerValueControlManager::beginOpen);

    private final String name;
    private final Supplier<LingtaiPage> factory;
    private final Runnable refresh;

    LingtaiSection(String name, Supplier<LingtaiPage> factory, Runnable refresh) {
        this.name = name;
        this.factory = factory;
        this.refresh = refresh;
    }

    public Component title() {
        return Component.translatable("screen.ninecun_lingtai.lingtai." + this.name);
    }

    public LingtaiPage create(LingtaiScreen host) {
        LingtaiPage page = this.factory.get();
        page.attach(host);
        return page;
    }

    public void refresh() {
        this.refresh.run();
    }
}
