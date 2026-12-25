package kr.biho.matjip.data.photo

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Test

class ImageRulesTest {
    @Test fun sampleSizeKeepsLongEdgeAtLeastMax() {
        assertEquals(1, ImageRules.sampleSize(1600, 1200))        // 작으면 그대로
        assertEquals(1, ImageRules.sampleSize(4000, 3000))        // 4000/2=2000 < 2048 → 1
        assertEquals(2, ImageRules.sampleSize(4096, 3072))        // 4096/2=2048 ≥ 2048 → 2
        assertEquals(4, ImageRules.sampleSize(9000, 6000))        // 9000/4=2250 ≥ 2048, /8=1125 → 4
        assertEquals(1, ImageRules.sampleSize(1200, 4000))        // 세로 사진도 긴 쪽 기준
    }

    @Test fun targetSizeFitsLongEdgeTo2048() {
        assertEquals(2048 to 1536, ImageRules.targetSize(4000, 3000))
        assertEquals(1536 to 2048, ImageRules.targetSize(3000, 4000))
        assertEquals(1600 to 1200, ImageRules.targetSize(1600, 1200))   // 작은 사진은 키우지 않는다
        assertEquals(2048 to 2048, ImageRules.targetSize(2048, 2048))
    }

    @Test fun orientationToRotation() {
        assertEquals(0, ImageRules.rotationDegrees(ExifInterface.ORIENTATION_NORMAL))
        assertEquals(0, ImageRules.rotationDegrees(ExifInterface.ORIENTATION_UNDEFINED))
        assertEquals(90, ImageRules.rotationDegrees(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(180, ImageRules.rotationDegrees(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(270, ImageRules.rotationDegrees(ExifInterface.ORIENTATION_ROTATE_270))
    }
}
