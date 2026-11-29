package com.guoche.teyvat_equipment.client.animation;

/** Samples the original opening and page-turn curves without advancing the clock during rendering. */
public final class SpellbookMotion {
    public record Frame(float open, float flip) {}

    SpellbookMotion() {}

    private int age;
    private int pageClock;
    private float open, previousOpen;
    private float flip, previousFlip;
    private float velocity;
    private float rotation, previousRotation;

    void tick(boolean handRaised, boolean charging, float releaseProgress) {
        tick(handRaised, charging, releaseProgress, false);
    }

    void tick(boolean handRaised, boolean charging, float releaseProgress, boolean channeling) {
        if (age == 0 && !handRaised) return;
        previousOpen = open;
        previousFlip = flip;
        // Apply the legacy book's smooth easing to both edges of a finite shot.
        float release = channeling ? 1 : smooth(releaseProgress < .375F ? releaseProgress / .375F : (1 - releaseProgress) / .625F);
        float opening = smooth((age - 3) / 10F);
        float target = (charging ? 1 : .78F + .22F * release) * opening;
        open = age <= 13 ? target : open + (target - open) * .22F;
        float settle = smooth((age - 16) / 24F);
        float speed = age < 3 ? 0 : .20F + ((charging ? .055F : .018F) - .20F) * settle;
        if (age >= 3) speed += (.24F - speed) * release;
        previousRotation = rotation;
        rotation += speed * 2;
        if (rotation >= (float) Math.TAU) {
            rotation -= (float) Math.TAU;
            previousRotation -= (float) Math.TAU;
        }
        int direction = pageClock % 160 < 80 ? 1 : -1;
        pageClock = (pageClock + 1) % 160;
        velocity += (speed * direction - velocity) * .9F;
        flip += velocity;
        if (Math.abs(flip) >= 16) {
            float offset = (float) Math.floor(flip / 16) * 16;
            flip -= offset;
            previousFlip -= offset;
        }
        age = Math.min(64, age + 1);
    }

    Frame frame(float partial) {
        float t = Math.max(0, Math.min(1, partial));
        return new Frame(previousOpen + (open - previousOpen) * t, previousFlip + (flip - previousFlip) * t);
    }

    float rotation(float partial) {
        float t = Math.max(0, Math.min(1, partial));
        return previousRotation + (rotation - previousRotation) * t;
    }

    void reset() {
        age = pageClock = 0;
        open = previousOpen = flip = previousFlip = velocity = 0;
        rotation = previousRotation = 0;
    }

    private static float smooth(float progress) {
        float t = Math.max(0, Math.min(1, progress));
        return t * t * (3 - 2 * t);
    }
}
