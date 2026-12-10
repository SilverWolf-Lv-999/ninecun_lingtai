package net.seraphina.ninecun_lingtai.utility;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BambooScrollLayoutUtilityTest {
    @Test
    void writesTitleVolumeAndAuthorOnSeparateBambooSlips() {
        assertEquals(List.of("道德经", "上卷", "老子著", "道可道", "非常道"),
                BambooScrollLayoutUtility.writtenSlips("《道德经》", "老子", 1, 2, 18, List.of("道可道", "非常道")));
        assertEquals(List.of("静夜思", "作者未知", "床前明月光"),
                BambooScrollLayoutUtility.writtenSlips("静夜思", " ", 1, 1, 18, List.of("床前明月光")));
    }

    @Test
    void partitionsLongContentIntoBalancedVolumesWithoutDroppingOrRepeatingSlips() {
        var slips = java.util.stream.IntStream.range(0, 193).mapToObj(Integer::toString).toList();
        var volumes = BambooScrollLayoutUtility.splitVolumes(slips, 96);
        assertEquals(List.of(65, 64, 64), volumes.stream().map(List::size).toList());
        assertEquals(slips, volumes.stream().flatMap(List::stream).toList());
        assertEquals(1, BambooScrollLayoutUtility.splitVolumes(slips.subList(0, 96), 96).size());
        assertEquals(2, BambooScrollLayoutUtility.splitVolumes(slips.subList(0, 97), 96).size());
        assertThrows(IllegalArgumentException.class, () -> BambooScrollLayoutUtility.splitVolumes(slips, 0));
    }

    @Test
    void namesSingleDoubleTripleAndNumberedVolumesWithTheAuthor() {
        assertEquals("《道德经》 · ⌈未知⌋", BambooScrollLayoutUtility.displayName("道德经", " ", 1, 1));
        assertEquals("《道德经》 · ⌈老子⌋ · [上卷]", BambooScrollLayoutUtility.displayName("道德经", "老子", 1, 2));
        assertEquals("《道德经》 · ⌈老子⌋ · [下卷]", BambooScrollLayoutUtility.displayName("道德经", "老子", 2, 2));
        assertEquals("《道德经》 · ⌈老子⌋ · [中卷]", BambooScrollLayoutUtility.displayName("道德经", "老子", 2, 3));
        assertEquals("《道德经》 · ⌈老子⌋ · [第三卷]", BambooScrollLayoutUtility.displayName("道德经", "老子", 3, 4));
        assertEquals("《道德经》 · ⌈老子⌋ · [第十一卷]", BambooScrollLayoutUtility.displayName("道德经", "老子", 11, 12));
    }

    @Test
    void splitsChineseAndWesternPunctuationWithoutEmptySlips() {
        assertEquals(List.of("道可道", "非常道", "名可名", "非常名", "甲", "乙", "丙", "丁"),
                BambooScrollLayoutUtility.split("“道可道，非常道；名可名，非常名。”\n甲!乙?丙...丁——", 18));
    }

    @Test
    void continuesLongSentencesOnNewSlipsWithoutLosingUnicodeCharacters() {
        assertEquals(List.of("甲𠀀乙", "丙丁戊", "己庚"),
                BambooScrollLayoutUtility.split("甲𠀀乙丙丁戊己庚。", 3));
    }

    @Test
    void handlesWhitespaceBlankContentAndExactColumnBoundaries() {
        assertEquals(List.of("甲乙", "丙丁"), BambooScrollLayoutUtility.split("甲 乙，\r\n丙　丁。", 2));
        assertEquals(List.of(""), BambooScrollLayoutUtility.split("\n　，……！", 18));
        assertEquals(List.of("甲乙", "丙"), BambooScrollLayoutUtility.split("甲乙 丙", 2));
        assertThrows(IllegalArgumentException.class, () -> BambooScrollLayoutUtility.split("甲", 0));
    }

    @Test
    void woundCrossSectionGrowsWithThePhysicalLength() {
        float shortRadius = BambooScrollLayoutUtility.radius(4);
        float longRadius = BambooScrollLayoutUtility.radius(80);
        assertTrue(longRadius > shortRadius);
        assertEquals(76 * BambooScrollLayoutUtility.SLIP_PITCH * BambooScrollLayoutUtility.LAYER_THICKNESS,
                Math.PI * (longRadius * longRadius - shortRadius * shortRadius), 0.00001D);
    }

    @Test
    void unrolledSlipsAreEvenlySpacedAndRemainOnOnePlane() {
        for (int index = 0; index < 80; index++) {
            var pose = BambooScrollLayoutUtility.pose(index, 80, 80);
            assertEquals(-(index + 0.5F) * BambooScrollLayoutUtility.SLIP_PITCH, pose.x(), 0.00001F);
            assertEquals(0.0F, pose.z());
            assertEquals(0.0F, pose.angle());
        }
    }

    @Test
    void eachSlipMeetsTheFlatSurfaceContinuouslyDuringUnrolling() {
        var before = BambooScrollLayoutUtility.pose(12, 12.4999F, 80);
        var after = BambooScrollLayoutUtility.pose(12, 12.5F, 80);
        assertEquals(after.x(), before.x(), 0.0001F);
        assertEquals(after.z(), before.z(), 0.0001F);
        assertEquals(after.angle(), before.angle(), 0.001F);
    }
}
