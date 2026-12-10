package net.seraphina.ninecun_lingtai.client.animation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BambooScrollAnimationTest {
    @Test
    void thirdPersonCameraArrivesBeforeTheScrollStartsOpening() {
        var animation = new BambooScrollAnimation(1000L, 1400.0D, 280.0D);
        assertEquals(0.5F, animation.sample(1140L).camera());
        assertEquals(0.0F, animation.sample(1279L).open());
        assertEquals(1.0F, animation.sample(1280L).camera());
        assertEquals(0.5F, animation.sample(1980L).open());
        assertEquals(1.0F, animation.sample(2680L).open());
    }

    @Test
    void closesTheScrollBeforeReturningTheCamera() {
        var animation = new BambooScrollAnimation(0L, 1400.0D, 280.0D);
        animation.close(2000L);
        assertEquals(0.5F, animation.sample(2490L).open());
        assertEquals(1.0F, animation.sample(2490L).camera());
        assertEquals(0.0F, animation.sample(2980L).open());
        assertEquals(0.5F, animation.sample(3120L).camera());
        assertFalse(animation.sample(3259L).finished());
        assertTrue(animation.sample(3260L).finished());
    }

    @Test
    void cancellingMidCameraMoveReversesFromTheCurrentPosition() {
        var animation = new BambooScrollAnimation(0L, 1400.0D, 280.0D);
        animation.close(140L);
        assertEquals(0.5F, animation.sample(140L).camera());
        assertEquals(0.25F, animation.sample(210L).camera());
        assertEquals(0.0F, animation.sample(210L).open());
        assertTrue(animation.sample(280L).finished());
    }

    @Test
    void firstPersonStartsImmediatelyAndRepeatedCloseDoesNotRestartTheReturn() {
        var animation = new BambooScrollAnimation(0L, 1400.0D, 0.0D);
        assertEquals(0.5F, animation.sample(700L).open());
        animation.close(700L);
        animation.close(900L);
        assertFalse(animation.sample(1189L).finished());
        assertTrue(animation.sample(1190L).finished());
        assertEquals(1.0F, animation.sample(1190L).camera());
    }
}
