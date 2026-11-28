package com.example.ui.components

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Release-pinned offline bank loader. Imported content is generic educational
 * material, not user data. Only the reviewed exact archive is accepted.
 * This is a local practice bank, not an authoritative assessment service.
 */
object DiagnosticBankArchive {
    const val RELEASE = "1.0.0"
    const val FILE_NAME = "Kiani_Diagnostic_Bank_Complete_96.zip"
    const val ASSET_PATH = "diagnostic/$FILE_NAME"
    const val SHA256 = "e8014b65d3e899f02c8d597ea0e869d365ccadb0ee942d9838c32c68b13c49ab"

    private val files = linkedMapOf(
        "diagnostic_bank_01_manga.json" to "b3f6904f2cbfdc6e51ab8b903486575e8e397ca6306fed1e7738f277e8ff71e9",
        "diagnostic_bank_02_lectura.json" to "c493c161ddb6488c825823e9968de695ec33e246a1c682cb1332f9d69abf62dd",
        "diagnostic_bank_03_debate.json" to "5fb13e749181db35bbd643af3d912c6aa18796514a573cb11e87a237e72b1651",
        "diagnostic_bank_04_simulacion.json" to "50adcd56c5899ce84737dfe7f4108050013a7ca5b8b3e25f6552b65d32ff4038",
        "diagnostic_bank_05_visual.json" to "74f3021a56229335a9d98b68dfd9f767ee322b7afde4eaaa44fffb4a03804cb7",
        "diagnostic_bank_06_juegos.json" to "3ec2eecd2aa449e2e3c9c62d1051e8a8afd40febcdcec74d2eafd2fd17bdd003",
        "diagnostic_bank_07_casos.json" to "d45dcfed0a329116d5c16f4fbe4aefd335fea5181800caa6340d45ca34ca44b4",
        "diagnostic_bank_08_audiovisual.json" to "69f5534eae3be1de76c7255a01650ce3a43525925624055b482261fccfd025ac"
    )

    private fun sha(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun boundedRead(stream: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = stream.read(buffer)
            if (n < 0) break
            require(out.size() + n <= limit) { "Archivo demasiado grande." }
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    fun read(bytes: ByteArray): List<JSONObject> {
        require(bytes.size <= 2_000_000 && sha(bytes) == SHA256) {
            "El ZIP no coincide con la edición revisada 1.0.0."
        }
        val banks = linkedMapOf<String, List<JSONObject>>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name in files) {
                    require(entry.name !in banks)
                    val data = boundedRead(zip, 250_000)
                    require(sha(data) == files.getValue(entry.name))
                    val root = JSONObject(data.toString(Charsets.UTF_8))
                    require(root.getString("version_esquema") == RELEASE)
                    val items = root.getJSONArray("actividades")
                    require(items.length() == 12)
                    banks[entry.name] = (0 until items.length()).map { items.getJSONObject(it) }
                }
                zip.closeEntry()
            }
        }
        require(banks.keys == files.keys)
        val items = files.keys.flatMap { banks.getValue(it) }
        require(items.size == 96 && items.map { it.getString("id") }.distinct().size == 96)
        require(items.groupingBy { it.getString("formato") }.eachCount() == bankFormatLabels.keys.associateWith { 12 })
        return items
    }

    private fun local(context: Context) = AtomicFile(File(context.filesDir, FILE_NAME))

    fun load(context: Context): List<JSONObject>? {
        val file = local(context)
        if (file.baseFile.exists()) return file.openRead().use { read(boundedRead(it, 2_000_000)) }
        return try {
            context.assets.open(ASSET_PATH).use { read(boundedRead(it, 2_000_000)) }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }

    fun import(context: Context, stream: InputStream): List<JSONObject> {
        val bytes = boundedRead(stream, 2_000_000)
        val items = read(bytes)
        val file = local(context)
        val output = file.startWrite()
        try {
            output.write(bytes)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
        return items
    }
}
