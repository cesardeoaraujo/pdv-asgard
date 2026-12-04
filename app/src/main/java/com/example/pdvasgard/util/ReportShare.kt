package com.example.pdvasgard.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Arquivo do relatório e envio pela tela de compartilhamento (imprimir, salvar, enviar). */
object ReportShare {

    fun reportFile(context: Context, dayId: Long): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        return File(dir, "relatorio-dia-$dayId.pdf")
    }

    fun comandaReportFile(context: Context, comandaId: Long): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        return File(dir, "relatorio-comanda-$comandaId.pdf")
    }

    fun share(context: Context, file: File, title: String = "Relatório do dia") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title))
    }
}
