package net.seraphina.ninecun_lingtai.common.cultivation;

import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility;
import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility.Point;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QiGuidingSessionTest {
    @Test
    void onlyHeldSweepsCollectAndTheSameLightCannotCountTwice() {
        QiGuidingSession session = new QiGuidingSession(23L, 0);
        Point light = session.motes[0];
        session.move(light.x(), light.y(), false);
        assertEquals(0, session.collectedCount);
        for (int i = 0; i < 20; i++) {
            session.move(light.x(), light.y(), true);
        }
        assertEquals(1, session.collectedCount);
        session.move(light.x(), light.y(), false);
        assertEquals(0, session.collectedCount);
    }

    @Test
    void fastMouseMovementCollectsLightsBetweenSamples() {
        QiGuidingSession session = new QiGuidingSession(1L, 0);
        Point light = session.motes[0];
        session.move(light.x(), light.y() - 0.08F, true);
        session.move(light.x(), light.y() + 0.08F, true);
        assertTrue(session.collectedCount > 0);
        assertEquals(0, session.collected[0]);
    }

    @Test
    void tenLightsFormAStrandThatSurvivesRelease() {
        QiGuidingSession session = collectedSession(0);
        assertEquals(10, session.collectedCount);
        session.move(0, 0, false);
        assertEquals(10, session.collectedCount);
        assertEquals(0, session.nextNode);
        assertFalse(session.move(0, -0.5F, true));
        assertEquals(0, session.nextNode);
    }

    @Test
    void cannotSkipTheRouteByJumpingToItsFarEndpoint() {
        QiGuidingSession session = collectedSession(0);
        Point start = session.circuit[0];
        session.move(start.x(), start.y(), true);
        Point next = session.circuit[1];
        session.move(next.x(), next.y(), true);
        assertEquals(2, session.nextNode);
        Point far = session.circuit[3];
        for (int i = 0; i < 100; i++) {
            assertFalse(session.move(far.x(), far.y(), true));
        }
        assertEquals(2, session.nextNode);
        assertFalse(session.move(Float.NaN, 0, true));
        assertEquals(2, session.nextNode);
    }

    @Test
    void allThirtySixCircuitsRequireReturningToTheDantian() {
        for (int cycle = 0; cycle < 36; cycle++) {
            QiGuidingSession session = collectedSession(cycle);
            Point start = session.circuit[0];
            assertFalse(session.move(start.x(), start.y(), true));
            boolean complete = false;
            for (int i = 1; i < session.circuit.length; i++) {
                Point a = session.circuit[i - 1];
                Point b = session.circuit[i];
                int steps = Math.max(1, (int) Math.ceil(Math.sqrt(a.distanceSquared(b)) / 0.015D));
                for (int j = 1; j <= steps; j++) {
                    boolean result = session.move(a.x() + (b.x() - a.x()) * j / steps,
                            a.y() + (b.y() - a.y()) * j / steps, true);
                    if (result) {
                        assertEquals(session.circuit.length - 1, i);
                        assertFalse(complete);
                        complete = true;
                    }
                }
            }
            assertTrue(complete, "cycle " + cycle);
            assertEquals(session.circuit.length, session.nextNode);
            assertEquals(session.circuit[0], session.circuit[session.circuit.length - 1]);
        }
    }

    @Test
    void detailedAndReducedMeridiansStayInsidePlayerBounds() {
        for (int count : new int[]{36, 365}) {
            var paths = QiGuidingLayoutUtility.meridians(count);
            assertEquals(count, paths.length);
            for (Point[] path : paths) {
                for (Point point : path) {
                    assertTrue(Math.abs(point.x()) <= 0.56F);
                    assertTrue(Math.abs(point.y()) <= 0.76F);
                }
            }
        }
    }

    private QiGuidingSession collectedSession(int cycle) {
        QiGuidingSession session = new QiGuidingSession(1234L + cycle, cycle);
        for (Point mote : session.motes) {
            if (session.collectedCount == 10) {
                break;
            }
            session.move(mote.x(), mote.y(), true);
        }
        return session;
    }
}
