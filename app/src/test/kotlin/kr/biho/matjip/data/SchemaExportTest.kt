package kr.biho.matjip.data.db

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 스키마 JSON이 커밋되어 있는지(TRD.md 6장 규칙 3). 단위 시험은 app/ 폴더에서 돈다. */
class SchemaExportTest {
    @Test fun schemaVersion1IsExported() {
        val dir = File("schemas")
        val found = dir.walkTopDown().filter { it.isFile && it.name == "1.json" && it.path.contains("AppDatabase") }.toList()
        assertTrue("app/schemas/…/AppDatabase/1.json 이 없다. 빌드(kspDebugKotlin)를 먼저 돌려 커밋한다", found.isNotEmpty())
        assertTrue(found.first().readText().contains("\"tableName\": \"records\""))
    }
}
