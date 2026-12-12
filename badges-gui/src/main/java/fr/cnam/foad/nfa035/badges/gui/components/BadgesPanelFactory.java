package fr.cnam.foad.nfa035.badges.gui.components;

import fr.cnam.foad.nfa035.badges.gui.view.DisplayedBadgeHolder;
import fr.cnam.foad.nfa035.badges.wallet.dao.DirectAccessBadgeWalletDAO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Commentez-moi
 */
@Component("badgePanelFactory")
@Order(value = 1)
public class BadgesPanelFactory  {

    private static final String RESOURCES_PATH = "badges-gui/src/main/resources/";

    @Autowired
    DisplayedBadgeHolder displayedBadgeHolder;

    @Qualifier("guiSelected")
    @Autowired
    DirectAccessBadgeWalletDAO dao;

    /**
     * Commentez-moi
     * @return BadgePanel
     */
    public BadgePanel createInstance() {
        return new BadgePanel(displayedBadgeHolder.getDisplayedBadge(), dao);
    }

}