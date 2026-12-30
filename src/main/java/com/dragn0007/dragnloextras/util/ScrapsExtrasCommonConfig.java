package com.dragn0007.dragnloextras.util;

import net.minecraftforge.common.ForgeConfigSpec;

public class ScrapsExtrasCommonConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue HYGIENE_SYSTEM;
    public static final ForgeConfigSpec.ConfigValue<Integer> DIRTY_TICK;
    public static final ForgeConfigSpec.BooleanValue DIRTY_IMMUNITY_DAMPER;
    public static final ForgeConfigSpec.ConfigValue<Integer> DIRTY_IMMUNITY_DAMPER_TICK;
//    public static final ForgeConfigSpec.BooleanValue GESTATION;
//    public static final ForgeConfigSpec.ConfigValue<Integer> SMALL_GESTATION_TIME;
//    public static final ForgeConfigSpec.ConfigValue<Integer> MEDIUM_GESTATION_TIME;
//    public static final ForgeConfigSpec.ConfigValue<Integer> LARGE_GESTATION_TIME;
    public static final ForgeConfigSpec.BooleanValue FEEDING_SYSTEM;
    public static final ForgeConfigSpec.BooleanValue HUNGRY_IMMUNITY_DAMPER;
    public static final ForgeConfigSpec.ConfigValue<Integer> HUNGRY_IMMUNITY_DAMPER_TICK;
    public static final ForgeConfigSpec.ConfigValue<Integer> MAX_TROUGH_FEED_AMOUNT;
    public static final ForgeConfigSpec.ConfigValue<Integer> MAX_BOWL_FEED_AMOUNT;
    public static final ForgeConfigSpec.ConfigValue<Integer> MAX_BOWL_RANGE;
    public static final ForgeConfigSpec.BooleanValue GRAZING;
    public static final ForgeConfigSpec.BooleanValue GRAZE_WHILE_GROUND_TIED;
    public static final ForgeConfigSpec.BooleanValue SEEK_FOOD;
    public static final ForgeConfigSpec.BooleanValue HORSE_FOOD;
    public static final ForgeConfigSpec.ConfigValue<Integer> HORSE_FEED_TICK;
    public static final ForgeConfigSpec.IntValue GRASS_FILL;
    public static final ForgeConfigSpec.IntValue GRAIN_FEED_FILL;
    public static final ForgeConfigSpec.IntValue HEARTY_GRAIN_FEED_FILL;
    public static final ForgeConfigSpec.IntValue KIBBLE_FILL;
    public static final ForgeConfigSpec.IntValue HEARTY_KIBBLE_FILL;
    public static final ForgeConfigSpec.IntValue GRASS_FILL_LIMIT;
    public static final ForgeConfigSpec.IntValue SEEK_FOOD_BELOW;
    public static final ForgeConfigSpec.IntValue TROUGH_SEARCH_RADIUS;
    public static final ForgeConfigSpec.IntValue GRASS_SEARCH_RADIUS;
    public static final ForgeConfigSpec.IntValue GRAZE_ANYWAY_CHANCE;
    public static final ForgeConfigSpec.IntValue EATING_TIME;
    public static final ForgeConfigSpec.BooleanValue DOG_FOOD;
    public static final ForgeConfigSpec.ConfigValue<Integer> DOG_FEED_TICK;
    public static final ForgeConfigSpec.BooleanValue WOLF_FOOD;
    public static final ForgeConfigSpec.ConfigValue<Integer> WOLF_FEED_TICK;
    public static final ForgeConfigSpec.BooleanValue CAT_FOOD;
    public static final ForgeConfigSpec.ConfigValue<Integer> CAT_FEED_TICK;
    public static final ForgeConfigSpec.BooleanValue OCELOT_FOOD;
    public static final ForgeConfigSpec.ConfigValue<Integer> OCELOT_FEED_TICK;
    public static final ForgeConfigSpec.BooleanValue AILMENT_SYSTEM;
    public static final ForgeConfigSpec.BooleanValue TREATMENTS;
    public static final ForgeConfigSpec.BooleanValue TREATMENT_RECIPES;
    public static final ForgeConfigSpec.BooleanValue LETHAL_INFECTIONS;
    public static final ForgeConfigSpec.ConfigValue<Integer> INFECTION_TICK;
    public static final ForgeConfigSpec.ConfigValue<Integer> INFECTION_DEATH_TICK;
    public static final ForgeConfigSpec.BooleanValue LETHAL_RABIES;
    public static final ForgeConfigSpec.ConfigValue<Integer> RABIES_TREATABLE_TICK;
    public static final ForgeConfigSpec.ConfigValue<Integer> RABIES_DEATH_TICK;
    public static final ForgeConfigSpec.BooleanValue LETHAL_HEARTWORMS;
    public static final ForgeConfigSpec.ConfigValue<Integer> HEARTWORMS_DEATH_TICK;
    public static final ForgeConfigSpec.ConfigValue<Integer> HEARTWORM_MED_GRACE;
    public static final ForgeConfigSpec.ConfigValue<Integer> HOOF_PICK_GRACE;
    public static final ForgeConfigSpec.BooleanValue INFECTIONS;
    public static final ForgeConfigSpec.BooleanValue RABIES;
    public static final ForgeConfigSpec.BooleanValue HOOF_ABSCESS;
    public static final ForgeConfigSpec.BooleanValue ABRASION;
    public static final ForgeConfigSpec.BooleanValue RAIN_ROT;
    public static final ForgeConfigSpec.BooleanValue EAR_INFECTION;
    public static final ForgeConfigSpec.BooleanValue FLEA_INFESTATION;
    public static final ForgeConfigSpec.BooleanValue HEARTWORMS;
    public static final ForgeConfigSpec.BooleanValue RINGWORM;
    public static final ForgeConfigSpec.BooleanValue BOTFLY_INFESTATION;
    public static final ForgeConfigSpec.BooleanValue MANGE;
    public static final ForgeConfigSpec.BooleanValue SADDLE_SORE;
    public static final ForgeConfigSpec.BooleanValue TRAITS_SYSTEM;
    public static final ForgeConfigSpec.BooleanValue TRAITS_BY_BREED;
    public static final ForgeConfigSpec.BooleanValue GOOD_TRAITS_ONLY;
//    public static final ForgeConfigSpec.BooleanValue AGING;
//    public static final ForgeConfigSpec.BooleanValue DEATH_OLD_AGE;
//    public static final ForgeConfigSpec.ConfigValue<Integer> YEAR;
//    public static final ForgeConfigSpec.ConfigValue<Integer> DAY_TICKS;
//    public static final ForgeConfigSpec.ConfigValue<Integer> SMALL_LIFESPAN;
//    public static final ForgeConfigSpec.ConfigValue<Integer> MEDIUM_LIFESPAN;
//    public static final ForgeConfigSpec.ConfigValue<Integer> LARGE_LIFESPAN;
public static final ForgeConfigSpec.ConfigValue<Integer> SMALL_GROWTH_TIME;
    public static final ForgeConfigSpec.ConfigValue<Integer> MEDIUM_GROWTH_TIME;
    public static final ForgeConfigSpec.ConfigValue<Integer> LARGE_GROWTH_TIME;
    public static final ForgeConfigSpec.BooleanValue BUTCHERING;
    public static final ForgeConfigSpec.BooleanValue HALTER;
    public static final ForgeConfigSpec.BooleanValue SPIKE_COLLAR;
    public static final ForgeConfigSpec.BooleanValue SLEEPING;
    public static final ForgeConfigSpec.BooleanValue SWIMMING;
    public static final ForgeConfigSpec.ConfigValue<Integer> CORPSE_DECOMP_TIMER;
    public static final ForgeConfigSpec.BooleanValue SEE_EXTRA_INFO;
    public static final ForgeConfigSpec.BooleanValue REINS;

    static {
        BUILDER.comment("Welcome to Scraps & Extras! Here, you can configure this entire mod to your liking. " +
                "\nKeep in mind these configs and features only apply to specific O-Animals; not vanilla or other modded ones.");

        BUILDER.push("Hygiene & Welfare");
        HYGIENE_SYSTEM = BUILDER.define("Hygiene System Enabled", true);
        DIRTY_TICK = BUILDER.comment("The amount of time at which an animal becomes dirty. Default is 72000 ticks.")
                .define("Dirty Tick", 72000);
        DIRTY_IMMUNITY_DAMPER = BUILDER.comment("Should being dirty negatively affect an animal's immune system (making it easier for them to become sick)?")
                .define("Dirty Immunity Damper", true);
        DIRTY_IMMUNITY_DAMPER_TICK = BUILDER.comment("The amount of time at which an animal's immune system becomes dampened from being dirty. Default is 72000 ticks.")
                .define("Dirty Immunity Damper Tick", 72000);
//        GESTATION = BUILDER.comment("Should female animals become pregnant and have a gestation period after breeding? This requires the (LO) Genders Affect Breeding config to be on.")
//                .define("Animal Gestation", true);
//        LARGE_GESTATION_TIME = BUILDER.comment("The amount of time at which a large-sized animal gestates. Default is 72000 ticks.")
//                .define("Large Animal Gestation Tick", 72000);
//        MEDIUM_GESTATION_TIME = BUILDER.comment("The amount of time at which a medium-sized animal gestates. Default is 48000 ticks.")
//                .define("Medium Animal Gestation Tick", 48000);
//        SMALL_GESTATION_TIME = BUILDER.comment("The amount of time at which a small-sized animal gestates. Default is 24000 ticks.")
//                .define("Small Animal Gestation Tick", 24000);
        BUILDER.pop();

        BUILDER.push("Food");
        FEEDING_SYSTEM = BUILDER.define("Feeding System Enabled", true);
        HUNGRY_IMMUNITY_DAMPER = BUILDER.comment("Should starving negatively affect an animal's immune system (making it easier for them to become sick)?")
                .define("Starving Immunity Damper", true);
        HUNGRY_IMMUNITY_DAMPER_TICK = BUILDER.comment("The amount of time at which an animal's immune system becomes dampened from starving. Default is 72000 ticks.")
                .define("Starving Immunity Damper Tick", 72000);
        MAX_TROUGH_FEED_AMOUNT = BUILDER.comment("The maximum amount of food in a Trough. Default is 200. Range: 1 - 500")
                .define("Max Food in Trough", 200);
        MAX_BOWL_FEED_AMOUNT = BUILDER.comment("The maximum amount of food in a Bowl. Default is 50. Range: 1 - 500")
                .define("Max Food in Bowl", 50);
        MAX_BOWL_RANGE = BUILDER.comment("How far (in blocks) a hungry pet looks for a Bowl. A pet that's sitting eats from a Bowl this close without moving. Default is 16.")
                .define("Max Bowl Range", 16);
        GRAZING = BUILDER.comment("Should grazing animals, such as horses for example, be able to \"graze\" on grass so they don't starve?")
                .define("Herbivores Can Graze", true);
        GRAZE_WHILE_GROUND_TIED = BUILDER.comment("Should ground-tied mounts be able to graze on the grass they're standing on? They won't walk anywhere to eat. Default is false.")
                .define("Graze While Ground Tied", false);
        SEEK_FOOD = BUILDER.comment("Should animals that can eat be able to eat from Troughs or Bowls?")
                .define("Eat From Trough/ Bowl", true);
        GRASS_FILL = BUILDER.comment("How much one block of grass fills a mount's hunger meter (out of 100). Default is 10.")
                .defineInRange("Grass Fill Amount", 10, 1, 100);
        GRAIN_FEED_FILL = BUILDER.comment("How much one Grain Feed fills a mount's hunger meter (out of 100), by hand or in a trough. Default is 25.")
                .defineInRange("Grain Feed Fill Amount", 25, 1, 100);
        HEARTY_GRAIN_FEED_FILL = BUILDER.comment("How much one Hearty Grain Feed fills a mount's hunger meter (out of 100), by hand or in a trough. Default is 50.")
                .defineInRange("Hearty Grain Feed Fill Amount", 50, 1, 100);
        KIBBLE_FILL = BUILDER.comment("How much one Kibble fills a pet's hunger meter (out of 100), by hand or in a bowl. Default is 25.")
                .defineInRange("Kibble Fill Amount", 25, 1, 100);
        HEARTY_KIBBLE_FILL = BUILDER.comment("How much one Hearty Kibble fills a pet's hunger meter (out of 100), by hand or in a bowl. Default is 50.")
                .defineInRange("Hearty Kibble Fill Amount", 50, 1, 100);
        GRASS_FILL_LIMIT = BUILDER.comment("How full grass alone can make a mount (out of 100). Grain always fills it to 100. Default is 80.")
                .defineInRange("Grass Fill Limit", 80, 1, 100);
        SEEK_FOOD_BELOW = BUILDER.comment("Mounts go looking for grass or a trough once their hunger meter is at or below this (out of 100). Default is 60.")
                .defineInRange("Look For Food At", 60, 0, 100);
        TROUGH_SEARCH_RADIUS = BUILDER.comment("How far (in blocks) a hungry mount looks for a feed trough. Default is 16.")
                .defineInRange("Trough Search Radius", 16, 1, 32);
        GRASS_SEARCH_RADIUS = BUILDER.comment("How far (in blocks) a hungry mount looks for grass. Default is 10.")
                .defineInRange("Grass Search Radius", 10, 1, 32);
        GRAZE_ANYWAY_CHANCE = BUILDER.comment("When a trough and grass are both nearby, the percent chance a mount grazes instead of eating grain. Default is 25.")
                .defineInRange("Graze Instead Of Grain Chance", 25, 0, 100);
        EATING_TIME = BUILDER.comment("How long (in ticks) a mount stands and eats each bite. Default is 40 (2 seconds).")
                .defineInRange("Eating Time", 40, 1, 200);
        HORSE_FOOD = BUILDER.comment("Do horses, donkeys, mules, camels and caribou get hungry?").define("Equines Need Food", true);
        HORSE_FEED_TICK = BUILDER.comment("The amount of time at which a equine/ camel/ caribou needs to be fed. Default is 48000 ticks.")
                .define("Equine/ Camel/ Caribou Feed Tick", 48000);
        DOG_FOOD = BUILDER.comment("Do dogs get hungry?").define("Dogs Need Food", true);
        DOG_FEED_TICK = BUILDER.comment("The amount of time at which a dog needs to be fed. Default is 48000 ticks.")
                .define("Dog Feed Tick", 48000);
        WOLF_FOOD = BUILDER.comment("Do wolves get hungry?").define("Wolves Need Food", true);
        WOLF_FEED_TICK = BUILDER.comment("The amount of time at which a wolf needs to be fed. Default is 72000 ticks.")
                .define("Wolf Feed Tick", 72000);
        CAT_FOOD = BUILDER.comment("Do cats get hungry?").define("Cats Need Food", true);
        CAT_FEED_TICK = BUILDER.comment("The amount of time at which a cat needs to be fed. Default is 48000 ticks.")
                .define("Cat Feed Tick", 48000);
        OCELOT_FOOD = BUILDER.comment("Do ocelots get hungry?").define("Ocelots Need Food", true);
        OCELOT_FEED_TICK = BUILDER.comment("The amount of time at which an ocelot needs to be fed. Default is 72000 ticks.")
                .define("Ocelot Feed Tick", 72000);
        BUILDER.pop();

        BUILDER.push("Ailments");
        AILMENT_SYSTEM = BUILDER.define("Ailment System Enabled", true);
        TREATMENTS = BUILDER.comment("Should treatments/ medical items work?")
                .define("Treatments Enabled", true);
        TREATMENT_RECIPES = BUILDER.comment("Should players be able to craft treatments/ medical items?")
                .define("Treatment Crafting Enabled", true);
        LETHAL_INFECTIONS = BUILDER.comment("Should infections eventually become lethal if left untreated?")
                .define("Lethal Infections", true);
        INFECTION_TICK = BUILDER.comment("The amount of time at which a wound or small infection becomes fully infected. Default is 72000 ticks.")
                .define("Infection Tick", 72000);
        INFECTION_DEATH_TICK = BUILDER.comment("The amount of time at which an infection becomes deadly. Default is 168,000 ticks.")
                .define("Infection Death Tick", 168000);
        LETHAL_RABIES = BUILDER.comment("Should rabies eventually become lethal if left untreated?")
                .define("Lethal Rabies", true);
        RABIES_TREATABLE_TICK = BUILDER.comment("The amount of time at which rabies becomes untreatable. Set higher to give more time for treatment. Default is 72000 ticks.")
                .define("Rabies Treatable Tick", 72000);
        RABIES_DEATH_TICK = BUILDER.comment("The amount of time at which rabies becomes deadly and begins killing an animal. Default is 168,000 ticks.")
                .define("Rabies Death Tick", 168000);
        LETHAL_HEARTWORMS = BUILDER.comment("Should heartworms eventually become lethal if left untreated?")
                .define("Lethal Heartworms", true);
        HEARTWORMS_DEATH_TICK = BUILDER.comment("The amount of time at which heartworms become deadly. Default is 168,000 ticks.")
                .define("Heartworms Death Tick", 168000);
        HEARTWORM_MED_GRACE = BUILDER.comment("The amount of grace period against Heartworms after giving an animal Heartworm Medicine. Default is 168,000 ticks.")
                .define("Heartworm Med vs Heartworms Grace Period Tick", 168000);
        HOOF_PICK_GRACE = BUILDER.comment("The amount of grace period against Hoof Abscesses after picking an animal's hooves. Default is 168,000 ticks.")
                .define("Hoof Pick vs Hoof Abscesses Grace Period Tick", 168000);
        INFECTIONS = BUILDER.define("Infection Enabled", true);
        RABIES = BUILDER.define("Rabies Enabled", true);
        HOOF_ABSCESS = BUILDER.define("Hoof Abscess Enabled", true);
        ABRASION = BUILDER.define("Abrasion Enabled", true);
        RAIN_ROT = BUILDER.define("Rain Rot Enabled", true);
        EAR_INFECTION = BUILDER.define("Ear Infection Enabled", true);
        FLEA_INFESTATION = BUILDER.define("Flea Infestation Enabled", true);
        HEARTWORMS = BUILDER.define("Heartworms Enabled", true);
        RINGWORM = BUILDER.define("Ringworm Enabled", true);
        BOTFLY_INFESTATION = BUILDER.define("Botfly Infestation", true);
        MANGE = BUILDER.define("Mange Enabled", true);
        SADDLE_SORE = BUILDER.define("Saddle Sore Enabled", true);
        BUILDER.pop();

        BUILDER.push("Traits");
        TRAITS_SYSTEM = BUILDER.define("Traits System Enabled", true);
        TRAITS_BY_BREED = BUILDER.comment("Should traits depend on the breed of the animal? (For example, Draft horses are more likely to get a \"strong\"-type trait)")
                .define("Traits Chance By Breed", true);
        GOOD_TRAITS_ONLY = BUILDER.comment("Should animals only be allowed to spawn/ be born with beneficial traits? This does not change already-existing animals' traits.")
                .define("Good Traits Only", false);
        BUILDER.pop();

        BUILDER.push("Aging");
//        AGING = BUILDER.define("Aging Enabled", true);
//        DEATH_OLD_AGE = BUILDER.define("Death by Old Age Enabled", false);
//        YEAR = BUILDER.comment("The amount of in-game days that add up to an entire in-game year. Default is 96. Used for animal lifespans.")
//                .define("Days per Year", 96);
//        DAY_TICKS = BUILDER.comment("The amount of ticks that add up to an entire in-game day. Default is 24000 (vanilla). Used for animal lifespans.")
//                .define("Ticks per Day", 24000);
//        SMALL_LIFESPAN = BUILDER.comment("The maximum lifespan, in years, that a small-sized animal will live. Default is 6 years.")
//                .define("Small Animal Lifespan", 6);
//        MEDIUM_LIFESPAN = BUILDER.comment("The maximum lifespan, in years, that a medium-sized animal will live. Default is 12 years.")
//                .define("Medium Animal Lifespan", 12);
//        LARGE_LIFESPAN = BUILDER.comment("The maximum lifespan, in years, that a large-sized animal will live. Default is 24 years.")
//                .define("Large Animal Lifespan", 24);
        SMALL_GROWTH_TIME = BUILDER.comment("The amount of time it takes for a small-sized baby animal to grow up. Default is 168,000 ticks.")
                .define("Small Animal Growth Time", 168000);
        MEDIUM_GROWTH_TIME = BUILDER.comment("The amount of time it takes for a medium-sized baby animal to grow up. Default is 252,000 ticks.")
                .define("Medium Animal Growth Time", 252000);
        LARGE_GROWTH_TIME = BUILDER.comment("The amount of time it takes for a large-sized baby animal to grow up. Default is 336,000 ticks.")
                .define("Large Animal Growth Time", 336000);
        BUILDER.pop();

        BUILDER.push("Misc");
        BUTCHERING = BUILDER.define("Butchering System Enabled", true);
        HALTER = BUILDER.define("Halter Owner Following Enabled", true);
        REINS = BUILDER.define("Lead Saddle Mounts by Reins Enabled", true);
        SPIKE_COLLAR = BUILDER.define("Spike Collar Thorns Enabled", true);
        SLEEPING = BUILDER.define("Animals Sleep at Night", true);
        SWIMMING = BUILDER.define("Mounts Can Swim", true);
        CORPSE_DECOMP_TIMER = BUILDER.comment("The amount of time it takes for an animal carcass to decompose (despawn). Default is 6000 ticks (5 minutes).")
                .define("Animal Carcass Despawn Time", 6000);
        SEE_EXTRA_INFO = BUILDER.define("Survival Players See Hunger & Dirtiness (Jade Display)", true);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }
}
