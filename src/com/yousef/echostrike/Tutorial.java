package com.yousef.echostrike;

/** The spoken first-run walkthrough. One line per screen tap. */
final class Tutorial {
    static final String[] LINES = new String[]{
            "Echo Strike. An audio arena shooter. Nothing here needs your eyes: enemies, "
                    + "your health and your ammo all reach you by sound. Tap anywhere to continue.",
            "Moving. The left half of the screen is your legs. Drag right to turn right, "
                    + "drag left to turn left, drag up to walk forward, drag down to step back. "
                    + "Tap the left half any time to hear your health, ammo and the nearest enemy.",
            "Shooting. The right half is your weapon. Tap to fire once. Hold your finger down "
                    + "to keep firing. Swipe up or down on the right half to change weapon.",
            "Two fingers. Tap with two fingers to reload. Swipe down with two fingers to heal "
                    + "with a medkit. Three fingers pauses the game.",
            "Your enemies. A drone whines high and wobbles: it is fast and fragile. "
                    + "A brute thumps low and slow: it hits hard. A stalker clicks and circles "
                    + "sideways: it is quiet, so listen carefully. The louder and the brighter a "
                    + "sound is, the closer it is. Turn until the sound sits in the middle of your "
                    + "head, then fire.",
            "Headphones make a big difference. Let us try it. A drone is straight ahead. "
                    + "Turn towards the whine and shoot it down."
    };
    private Tutorial() {}
}
