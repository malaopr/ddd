package archiver

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

fun createZipArchive(
    sourceDir: File,
    archivePath: String,
    extensions: Set<String> = setOf("txt", "log")
) {
    require(sourceDir.exists() && sourceDir.isDirectory) {
        "Каталог не существует: ${sourceDir.absolutePath}"
    }

    val archiveFile = File(archivePath)
    archiveFile.parentFile?.mkdirs()

    val allFiles = sourceDir
        .walkTopDown()
        .filter { it.isFile }
        .filter { file ->
            extensions.isEmpty() || file.extension.lowercase() in extensions
        }
        .toList()

    if (allFiles.isEmpty()) {
        println("Не найдено файлов с расширениями: $extensions в каталоге: ${sourceDir.absolutePath}")
        return
    }

    println("Создание архива: $archivePath")
    println("Исходный каталог: ${sourceDir.absolutePath}")
    println("-".repeat(60))

    FileOutputStream(archiveFile).use { fos ->
        ZipOutputStream(fos).use { zos ->
            for (file in allFiles) {
                val entryName = file.relativeTo(sourceDir).path
                    .replace(File.separatorChar, '/')

                val entry = ZipEntry(entryName)
                entry.size = file.length()

                zos.putNextEntry(entry)

                FileInputStream(file).use { fis ->
                    fis.copyTo(zos)
                }

                zos.closeEntry()

                println("  + %-40s  %,d байт".format(entryName, file.length()))
            }
        }
    }

    println("-".repeat(60))
    println("Готово. Файлов добавлено: ${allFiles.size}")
    println("Размер архива: %,d байт".format(archiveFile.length()))
}

fun main() {
    val sourceDir = File("logs")
    val archivePath = "archive.zip"

    if (!sourceDir.exists()) {
        sourceDir.mkdirs()
        File(sourceDir, "readme.txt").writeText("Hello, this is a test file!")
        File(sourceDir, "data.txt").writeText("Important data\nLine 2\nLine 3")
        File(sourceDir, "app.log").writeText("INFO: Application started\nERROR: Something happened")
        println("Созданы тестовые файлы в папке 'logs'")
        println()
    }

    createZipArchive(
        sourceDir = sourceDir,
        archivePath = archivePath,
        extensions = setOf("txt", "log")
    )
}