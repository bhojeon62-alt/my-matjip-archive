package kr.biho.matjip.data.photo

import androidx.exifinterface.media.ExifInterface

/** 사진 줄이기·방향 규칙(TRD.md 3장)의 계산 부분. 안드로이드 Bitmap과 분리해 자동 시험한다. */
object ImageRules {
    const val MAX_EDGE = 2048
    const val JPEG_QUALITY = 85

    /**
     * BitmapFactory.Options.inSampleSize: 2의 거듭제곱 중, 줄인 뒤에도 긴 쪽이 [maxEdge] 이상으로 남는 가장 큰 값.
     * 수천만 화소 사진을 통째로 메모리에 올리지 않기 위한 1차 축소다. 정확한 크기는 [targetSize]로 맞춘다.
     */
    fun sampleSize(width: Int, height: Int, maxEdge: Int = MAX_EDGE): Int {
        var sample = 1
        val longEdge = maxOf(width, height)
        while (longEdge / (sample * 2) >= maxEdge) sample *= 2
        return sample
    }

    /** 긴 쪽이 [maxEdge]를 넘으면 비율을 지켜 줄인 크기. 넘지 않으면 그대로. */
    fun targetSize(width: Int, height: Int, maxEdge: Int = MAX_EDGE): Pair<Int, Int> {
        val longEdge = maxOf(width, height)
        if (longEdge <= maxEdge) return width to height
        val scale = maxEdge.toDouble() / longEdge
        return maxOf(1, Math.round(width * scale).toInt()) to maxOf(1, Math.round(height * scale).toInt())
    }

    /** EXIF 방향 값 → 시계 방향 회전 각도. 뒤집기(flip)는 돌리기만 적용한다(사진기 사진에는 거의 없다). */
    fun rotationDegrees(exifOrientation: Int): Int = when (exifOrientation) {
        ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
        ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
        ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
        else -> 0
    }
}
