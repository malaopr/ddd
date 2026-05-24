package archiver

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path
import java.util.zip.ZipFile

class ArchiverTest {

    @TempDir
    lateinit var tempDir: Path

    private fun buildTestTree(): File {
        val root = tempDir.resolve("project_data").toFile().also { it.mkdirs() }

        root.resolve("readme.txt").writeText("Hello world")
        root.resolve("notes.txt").writeText("Some notes\nLine 2")
        root.resolve("app.log").writeText("INFO started\nERROR failed")
        root.resolve("image.png").writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))

        val sub = root.resolve("sub").also { it.mkdirs() }
        sub.resolve("server.log").writeText("WARN disk low")
        sub.resolve("data.csv").writeText("a,b,c")

        return root
    }

    @Test
    fun `архив создаётся и содержит только txt и log файлы`() {
        val src     = buildTestTree()
        val archive = tempDir.resolve("out.zip").toString()

        createZipArchive(src, archive)

        assertTrue(File(archive).exists(), "Архив должен быть создан")

        ZipFile(archive).use { zip ->
            val names = zip.entries().toList().map { it.name }
            println("Записи в архиве: $names")

            assertTrue(names.any { it.endsWith("readme.txt") })
            assertTrue(names.any { it.endsWith("notes.txt") })
            assertTrue(names.any { it.endsWith("app.log") })
            assertTrue(names.any { it == "sub/server.log" })

            assertFalse(names.any { it.endsWith(".png") })
            assertFalse(names.any { it.endsWith(".csv") })
        }
    }

    @Test
    fun `структура подкаталогов сохраняется`() {
        val src     = buildTestTree()
        val archive = tempDir.resolve("nested.zip").toString()

        createZipArchive(src, archive)

        ZipFile(archive).use { zip ->
            val names = zip.entries().toList().map { it.name }
            assertTrue(names.contains("sub/server.log"),
                "Путь подкаталога должен сохраняться в архиве")
        }
    }

    @Test
    fun `содержимое файлов сохраняется корректно`() {
        val src     = buildTestTree()
        val archive = tempDir.resolve("content.zip").toString()

        createZipArchive(src, archive)

        ZipFile(archive).use { zip ->
            val entry   = zip.getEntry("readme.txt")
            assertNotNull(entry, "readme.txt должен быть в архиве")
            val content = zip.getInputStream(entry).bufferedReader().readText()
            assertEquals("Hello world", content)
        }
    }

    @Test
    fun `пустой каталог не вызывает исключений`() {
        val empty   = tempDir.resolve("empty").toFile().also { it.mkdirs() }
        val archive = tempDir.resolve("empty.zip").toString()

        assertDoesNotThrow {
            createZipArchive(empty, archive)
        }

    }

    @Test
    fun `несуществующий каталог вызывает IllegalArgumentException`() {
        val missing = tempDir.resolve("no_such_dir").toFile()
        val archive = tempDir.resolve("fail.zip").toString()

        assertThrows(IllegalArgumentException::class.java) {
            createZipArchive(missing, archive)
        }
    }

    @Test
    fun `фильтр по расширению работает корректно`() {
        val src     = buildTestTree()
        val archive = tempDir.resolve("only_log.zip").toString()

        createZipArchive(src, archive, extensions = setOf("log"))

        ZipFile(archive).use { zip ->
            val names = zip.entries().toList().map { it.name }
            assertTrue(names.all { it.endsWith(".log") },
                "В архиве должны быть только .log файлы, но нашлись: $names")
        }
    }
}
