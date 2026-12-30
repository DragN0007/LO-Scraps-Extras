package com.dragn0007.dragnloextras.util.traits;

public enum Trait {
    //when adding to trait list, add to BabyTraitHelper and BaseTraitHelper.
    BRAVE, //0
    IMMUNOCOMPETENT, //1
    SWIFT, //2
    VAULTER, //3
    CLIMBER, //4
    BUSTER, //5
    STURDY, //6
    COWARDLY, //7
    IMMUNOSUPPRESSED, //8
    STUBBORN, //9
    LAGGARD, //10
    FRAIL, //11
    MEAN, //12
    NONE, //13
    SWIMMER, //14
    SINKER, //15
    ;

    // capability value for an animal that hasn't been given a trait yet
    public static final int UNASSIGNED = -1;

    // traits skipped when "good traits only" is on
    public static boolean isBad(int trait) {
        return trait == 7 || trait == 8 || trait == 9 || trait == 10 || trait == 11 || trait == 12 || trait == 15;
    }

    private static final String[] NAMES = {"Brave", "Immunocompetent", "Swift", "Vaulter", "Climber", "Buster", "Sturdy",
            "Cowardly", "Immunosuppressed", "Stubborn", "Laggard", "Frail", "Hot-Headed", "None", "Swimmer", "Sinker"};

    public static String displayName(int trait) {
        return trait >= 0 && trait < NAMES.length ? NAMES[trait] : "None";
    }
}
