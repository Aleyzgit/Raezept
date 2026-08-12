package de.raezept;

public enum Lang {
    DE, EN;

    public boolean de() { return this == DE; }

    public String text(String german, String english) { return de() ? german : english; }
}
