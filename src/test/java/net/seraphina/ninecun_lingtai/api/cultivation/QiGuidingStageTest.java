package net.seraphina.ninecun_lingtai.api.cultivation;

import net.seraphina.ninecun_lingtai.utility.CultivationUtility;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

class QiGuidingStageTest {
    @Test
    void guidingHasOneStageAndAdvancesDirectlyToQiRefining() {
        CultivationStage guiding = new CultivationStage(CultivationRealm.QI_GUIDING, 1);
        assertEquals(CultivationStage.first(), guiding.next().orElseThrow());
        assertEquals("引气", CultivationUtility.getDisplayName(guiding));
        assertEquals(-1, CultivationUtility.getProgressionIndex(guiding));
        assertThrows(IllegalArgumentException.class, () -> new CultivationStage(CultivationRealm.QI_GUIDING, 2));
        assertFalse(CultivationRealm.QI_GUIDING.usesHeavenlyLayerName());
        assertTrue(CultivationRealm.IMMORTAL.next().isEmpty());
    }

    @Test
    void existingRealmIdsRequirementsAndProgressionRemainUnchanged() {
        assertEquals(0, CultivationRealm.QI_REFINING.ordinal());
        assertEquals(8, CultivationRealm.IMMORTAL.ordinal());
        assertEquals(0, CultivationUtility.getProgressionIndex(CultivationStage.first()));
        assertEquals(BigInteger.valueOf(25), CultivationUtility.getRequiredSpiritualEnergy(CultivationStage.first()));
        assertEquals(BigInteger.valueOf(3860), CultivationUtility.getRequiredSpiritualEnergy(
                new CultivationStage(CultivationRealm.FOUNDATION_ESTABLISHMENT, 1)));
        assertEquals(BigInteger.valueOf(11570), CultivationUtility.getRequiredSpiritualEnergy(
                new CultivationStage(CultivationRealm.FOUNDATION_ESTABLISHMENT, 2)));
        assertTrue(CultivationRealm.QI_GUIDING.getRank() < CultivationRealm.QI_REFINING.getRank());
    }
}
