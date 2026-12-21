package dev.gm05.consecutivepractices.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.ByteString.Companion.encodeUtf8

internal class TrainerPortfolioDownloader(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .followSslRedirects(false)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    fun isValidUrl(url: String): Boolean = url.toHttpUrlOrNull()?.isHttps == true

    fun download(url: String): Uri {
        val request = Request.Builder().url(url).build()
        val directory = File(context.cacheDir, "trainer-portfolio").apply { mkdirs() }
        val temporary = File.createTempFile("portfolio-", ".tmp", directory)
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val source = response.body.source()
                if (!source.rangeEquals(0, "%PDF-".encodeUtf8())) throw IOException("Expected a PDF file")
                temporary.outputStream().use { output -> source.inputStream().copyTo(output) }
            }
            val file = File(directory, "trainer-portfolio.pdf")
            if (!temporary.renameTo(file)) throw IOException("Could not save portfolio")
            return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        } finally {
            temporary.delete()
        }
    }
}
