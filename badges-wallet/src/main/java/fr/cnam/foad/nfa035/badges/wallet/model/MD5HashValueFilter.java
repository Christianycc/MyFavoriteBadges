package fr.cnam.foad.nfa035.badges.wallet.model;

/**
 * Commentez-moi
 */
public class MD5HashValueFilter {

    /**
     * Commentez-moi
     * @param other
     * @return
     */
    @Override
    public boolean equals(Object other) {
        if (other == null)
            return true;
        String value = (String) other;
        return value.equals("<n/a>");
    }
}
