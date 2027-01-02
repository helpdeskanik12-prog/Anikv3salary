package com.anik.grade3.feature.payslip

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.anik.grade3.core.ui.components.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anik.grade3.core.ui.components.MonthSwitcherBar
import java.io.File
import java.io.FileInputStream

@Composable
fun PaySlipScreen(
    viewModel: PaySlipViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Automatically regenerate preview when month, summary, profile, or resolved company name changes
    LaunchedEffect(state.summary, state.profile, state.resolvedCompanyName) {
        val summary = state.summary ?: return@LaunchedEffect
        viewModel.generatePreview(summary, state.profile, state.resolvedCompanyName)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = state.pdfFile
        if (uri != null && file != null && file.exists()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                } ?: error("ফোল্ডারে লেখা যায়নি")
            }.onSuccess {
                viewModel.showMessage("PDF সফলভাবে সংরক্ষণ করা হয়েছে।")
            }.onFailure { e ->
                viewModel.showMessage("সংরক্ষণে সমস্যা: ${e.message}", isError = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MonthSwitcherBar(
            yearMonth = state.selectedMonth,
            onPrevious = viewModel::previousMonth,
            onNext = viewModel::nextMonth
        )

        if (state.resolvedCompanyName.isBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "কোম্পানির নাম যোগ করুন (আইডেন্টিটি ও আইডি কার্ড স্ক্রিনে উপরে)। এটি পে স্লিপের শিরোনামে দেখাবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (state.summary?.hasAttendanceEntries == false) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "এই মাসে এখনো কোনো হাজিরা নেই — সব হিসাব ০ দেখানো হচ্ছে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ব্যক্তিগত হিসাব: এই পে স্লিপটি আপনার সংরক্ষিত ডেটা থেকে তৈরি প্রাক্কলিত হিসাব—অফিসিয়াল নথি নয়।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Action buttons
        Button(
            onClick = {
                val suggestedName = "payslip_%04d_%02d.pdf".format(
                    state.selectedMonth.year,
                    state.selectedMonth.monthValue
                )
                savePdfLauncher.launch(suggestedName)
            },
            enabled = state.pdfFile != null && !state.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("PDF সেভ করুন")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val file = state.pdfFile ?: return@OutlinedButton
                    sharePdf(context, file)
                },
                enabled = state.pdfFile != null && !state.isGenerating,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("শেয়ার করুন")
            }
            OutlinedButton(
                onClick = {
                    val file = state.pdfFile ?: return@OutlinedButton
                    printPdf(context, file, "PaySlip_${state.selectedMonth}")
                },
                enabled = state.pdfFile != null && !state.isGenerating,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("প্রিন্ট করুন")
            }
        }

        state.message?.let { msg ->
            Surface(
                color = if (state.isError) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = msg,
                    color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        // A4 Preview container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(595f / 842f)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isGenerating -> CircularProgressIndicator()
                state.previewBitmap != null -> {
                    Image(
                        bitmap = state.previewBitmap!!.asImageBitmap(),
                        contentDescription = "A4 পে স্লিপ প্রিভিউ",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> Text("প্রিভিউ তৈরি হচ্ছে...")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

private fun sharePdf(context: Context, pdfFile: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        pdfFile
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "পে স্লিপ PDF শেয়ার করুন"))
}

private fun printPdf(context: Context, pdfFile: File, jobName: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val attributes = PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
        .build()
    printManager.print(jobName, PaySlipPrintAdapter(pdfFile, jobName), attributes)
}
