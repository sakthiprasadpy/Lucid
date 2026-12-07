package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import com.example.ui.CleanCutApp
import com.example.ui.CleanCutViewModel
import com.example.ui.theme.CleanCutTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: CleanCutViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            CleanCutTheme {
                val audioPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importAudioFile(uri)
                    }
                }

                CleanCutApp(
                    viewModel = viewModel,
                    onImportAudioClick = {
                        audioPickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onShareClipFile = { file, title ->
                        shareExportedClip(file, title)
                    }
                )
            }
        }
    }

    private fun shareExportedClip(file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            file
        )
        val mime = if (file.extension.lowercase() == "wav") "audio/wav" else "audio/mp4"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Share clean audio clip"))
    }
}
