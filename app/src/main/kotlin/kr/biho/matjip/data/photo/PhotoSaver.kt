package kr.biho.matjip.data.photo

import java.io.File

/** 저장 흐름이 쓰는 사진 저장소의 최소 면. PhotoStore가 구현하고, 자동 시험에서는 가짜로 바꾼다. */
interface PhotoSaver {
    fun fileNameFor(recordId: String): String
    suspend fun saveResized(source: File, recordId: String): File
    fun delete(name: String): Boolean
}
