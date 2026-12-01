package com.pulstotronic.serviceapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.github.barteksc.pdfviewer.PDFView

class PDFActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pdfName = intent.getStringExtra("pdfName") ?: return

        val pdfView = PDFView(this, null)
        setContentView(pdfView)

        pdfView.fromAsset(pdfName)
            .enableSwipe(true)
            .swipeHorizontal(false)
            .load()
    }
}