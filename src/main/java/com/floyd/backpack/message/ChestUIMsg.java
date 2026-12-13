package com.floyd.backpack.message;

import com.floyd.core.i18n.I18nMessageHolder;
import com.floyd.core.i18n.LocaleMessage;
import org.springframework.stereotype.Component;

/**
 *
 * @author floyd
 */
@Component
public class ChestUIMsg implements I18nMessageHolder {

    public static final LocaleMessage BACKPACK_TITLE =
            LocaleMessage.of("chest-ui.backpack-title", "§6Personal Storage");

    public static final LocaleMessage PLACEHOLDER_LOCKED_SLOT_NAME =
            LocaleMessage.of("chest-ui.placeholder.locked-slot-name", "§7Locked");

    public static final LocaleMessage PLACEHOLDER_NEXT_LEVEL_SLOT_NAME =
            LocaleMessage.of("chest-ui.placeholder.next-level-slot-name", "§aNext Level Unlock");

    public static final LocaleMessage PLACEHOLDER_NEXT_LEVEL_SLOT_LORE =
            LocaleMessage.of("chest-ui.placeholder.next-level-slot-lore", "§eShift+Left-click to upgrade");

    public static final LocaleMessage UPGRADE_CONFIRM_TITLE =
            LocaleMessage.of("chest-ui.upgrade-confirm.title", "§6Upgrade Confirmation");

    public static final LocaleMessage UPGRADE_CONFIRM_CURRENT_LV =
            LocaleMessage.of("chest-ui.upgrade-confirm.current-lv", "§eCurrent: Lv{0}");

    public static final LocaleMessage UPGRADE_CONFIRM_CURRENT_LV_LORE =
            LocaleMessage.of("chest-ui.upgrade-confirm.current-lv-lore", "§7{0} slots");

    public static final LocaleMessage UPGRADE_CONFIRM_ARROW =
            LocaleMessage.of("chest-ui.upgrade-confirm.arrow", "§7→");

    public static final LocaleMessage UPGRADE_CONFIRM_NEXT_LV =
            LocaleMessage.of("chest-ui.upgrade-confirm.next-lv", "§aNext: Lv{0}");

    public static final LocaleMessage UPGRADE_CONFIRM_NEXT_LV_LORE =
            LocaleMessage.of("chest-ui.upgrade-confirm.next-lv-lore", "§7{0} slots");

    public static final LocaleMessage UPGRADE_CONFIRM_COST_TITLE =
            LocaleMessage.of("chest-ui.upgrade-confirm.cost-title", "§eCost");

    public static final LocaleMessage UPGRADE_CONFIRM_COST_VALUE =
            LocaleMessage.of("chest-ui.upgrade-confirm.cost-value", "§6{0} coins");

    public static final LocaleMessage UPGRADE_CONFIRM_COST_PLACEHOLDER =
            LocaleMessage.of("chest-ui.upgrade-confirm.cost-placeholder", "§7Coming soon...");

    public static final LocaleMessage UPGRADE_CONFIRM_CONFIRM =
            LocaleMessage.of("chest-ui.upgrade-confirm.confirm", "§a✔ Confirm");

    public static final LocaleMessage UPGRADE_CONFIRM_CANCEL =
            LocaleMessage.of("chest-ui.upgrade-confirm.cancel", "§c✘ Cancel");

    public static final LocaleMessage UPGRADE_CONFIRM_SUCCESS =
            LocaleMessage.of("chest-ui.upgrade-confirm.success", "§aBackpack upgraded to Lv{0}! Capacity: {1} slots.");

    // ── 底栏导航（每页 45 存储格 + 9 导航格）──────────────────────────
    public static final LocaleMessage NAV_RETURN_NAME =
            LocaleMessage.of("chest-ui.nav.return-name", "§cBack");
    public static final LocaleMessage NAV_RETURN_LORE =
            LocaleMessage.of("chest-ui.nav.return-lore", "§7Close backpack");

    public static final LocaleMessage NAV_DEPOSIT_NAME =
            LocaleMessage.of("chest-ui.nav.deposit-name", "§aDeposit All");
    public static final LocaleMessage NAV_DEPOSIT_LORE1 =
            LocaleMessage.of("chest-ui.nav.deposit-lore1", "§7Store items from your inventory");
    public static final LocaleMessage NAV_DEPOSIT_LORE2 =
            LocaleMessage.of("chest-ui.nav.deposit-lore2", "§7(auto-merge into stacks)");

    public static final LocaleMessage NAV_PREV_NAME =
            LocaleMessage.of("chest-ui.nav.prev-name", "§ePrevious");
    public static final LocaleMessage NAV_PREV_FIRST =
            LocaleMessage.of("chest-ui.nav.prev-first", "§7First page");

    public static final LocaleMessage NAV_SORT_NAME =
            LocaleMessage.of("chest-ui.nav.sort-name", "§eSort");
    public static final LocaleMessage NAV_SORT_LORE =
            LocaleMessage.of("chest-ui.nav.sort-lore", "§7Merge stacks and compact");

    public static final LocaleMessage NAV_PAGE_NAME =
            LocaleMessage.of("chest-ui.nav.page-name", "§aPersonal Storage");
    public static final LocaleMessage NAV_PAGE_LINE =
            LocaleMessage.of("chest-ui.nav.page-line", "§ePage {0} / {1}");
    public static final LocaleMessage NAV_PAGE_CAPACITY =
            LocaleMessage.of("chest-ui.nav.page-capacity", "§7Capacity: {0} slots");
    public static final LocaleMessage NAV_PAGE_USED =
            LocaleMessage.of("chest-ui.nav.page-used", "§7Used: {0} slots");
    public static final LocaleMessage NAV_PAGE_LEVEL =
            LocaleMessage.of("chest-ui.nav.page-level", "§7Level: Lv{0}");

    public static final LocaleMessage NAV_WITHDRAW_NAME =
            LocaleMessage.of("chest-ui.nav.withdraw-name", "§6Withdraw All");
    public static final LocaleMessage NAV_WITHDRAW_LORE1 =
            LocaleMessage.of("chest-ui.nav.withdraw-lore1", "§7Take items out to your inventory");
    public static final LocaleMessage NAV_WITHDRAW_LORE2 =
            LocaleMessage.of("chest-ui.nav.withdraw-lore2", "§7Drop on ground if inventory is full");

    public static final LocaleMessage NAV_NEXT_NAME =
            LocaleMessage.of("chest-ui.nav.next-name", "§eNext");
    public static final LocaleMessage NAV_NEXT_LAST =
            LocaleMessage.of("chest-ui.nav.next-last", "§7Last page");

    public static final LocaleMessage NAV_HELP_NAME =
            LocaleMessage.of("chest-ui.nav.help-name", "§bHelp");
    public static final LocaleMessage NAV_HELP_LORE =
            LocaleMessage.of("chest-ui.nav.help-lore", "§7Click to view controls");

    public static final LocaleMessage NAV_UPGRADE_NAME =
            LocaleMessage.of("chest-ui.nav.upgrade-name", "§aUpgrade");
    public static final LocaleMessage NAV_UPGRADE_LORE_CLICK =
            LocaleMessage.of("chest-ui.nav.upgrade-lore-click", "§7Click to upgrade capacity");
    public static final LocaleMessage NAV_UPGRADE_NEXT_LEVEL =
            LocaleMessage.of("chest-ui.nav.upgrade-next-level", "§7Next: §aLv{0} §7· §e{1} slots");
    public static final LocaleMessage NAV_UPGRADE_COST =
            LocaleMessage.of("chest-ui.nav.upgrade-cost", "§7Cost: §6{0} coins");
    public static final LocaleMessage NAV_UPGRADE_BALANCE_ENOUGH =
            LocaleMessage.of("chest-ui.nav.upgrade-balance-enough", "§a✔ Enough balance, ready to upgrade");
    public static final LocaleMessage NAV_UPGRADE_BALANCE_INSUFFICIENT =
            LocaleMessage.of("chest-ui.nav.upgrade-balance-insufficient", "§c✘ Insufficient balance (current {0})");
    public static final LocaleMessage NAV_UPGRADE_BALANCE_UNKNOWN =
            LocaleMessage.of("chest-ui.nav.upgrade-balance-unknown", "§7Balance unknown");
    public static final LocaleMessage NAV_UPGRADE_MAX_LEVEL =
            LocaleMessage.of("chest-ui.nav.upgrade-max-level", "§7Max level reached");

    // 底栏「操作说明」弹窗
    public static final LocaleMessage NAV_HELP_HEADER =
            LocaleMessage.of("chest-ui.nav.help-header", "§6§lBackpack Controls");
    public static final LocaleMessage NAV_HELP_DEPOSIT =
            LocaleMessage.of("chest-ui.nav.help-deposit", "§7• §aDeposit All §7: store items from inventory (auto-merge stacks)");
    public static final LocaleMessage NAV_HELP_SORT =
            LocaleMessage.of("chest-ui.nav.help-sort", "§7• §eSort §7: merge stacks and compact");
    public static final LocaleMessage NAV_HELP_WITHDRAW =
            LocaleMessage.of("chest-ui.nav.help-withdraw", "§7• §6Withdraw All §7: take items back to inventory");
    public static final LocaleMessage NAV_HELP_UPGRADE =
            LocaleMessage.of("chest-ui.nav.help-upgrade", "§7• §aUpgrade §7: expand capacity with coins (bottom-right)");
    public static final LocaleMessage NAV_HELP_RETURN =
            LocaleMessage.of("chest-ui.nav.help-return", "§7• §cBack §7: close backpack");
    public static final LocaleMessage NAV_HELP_CAPACITY =
            LocaleMessage.of("chest-ui.nav.help-capacity", "§eCapacity scales with level, current Lv{0}");
}
