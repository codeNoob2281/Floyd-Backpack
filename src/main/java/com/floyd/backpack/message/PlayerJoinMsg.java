package com.floyd.backpack.message;

import com.floyd.core.i18n.I18nMessageHolder;
import com.floyd.core.i18n.LocaleMessage;
import org.springframework.stereotype.Component;

/**
 * 玩家进服提示消息（仅仓库相关内容）。
 *
 * @author floyd
 */
@Component
public class PlayerJoinMsg implements I18nMessageHolder {

    public static final LocaleMessage OPEN_BACKPACK =
            LocaleMessage.of("player-join.open-backpack",
                    "§6§lPersonal Storage §7- Type §a/bp §7to open your storage");

    public static final LocaleMessage NEWBIE_UPGRADE =
            LocaleMessage.of("player-join.newbie-upgrade",
                    "§bNewbie tip: expand your storage with coins via the §aUpgrade §bbutton at the bottom");
}
