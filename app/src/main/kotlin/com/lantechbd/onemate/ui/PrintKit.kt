package com.lantechbd.onemate.ui

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream

/** v0.1.454: hands a finished PDF to the print page of the phone; from there it goes to any printer that the phone knows. */
internal object PrintKit {
    /** [page] 0 A4, 1 A5, 2 Letter, 3 Legal, 4 A3. */
    fun size(page: Int): PrintAttributes.MediaSize = when (page) { 1 -> PrintAttributes.MediaSize.ISO_A5; 2 -> PrintAttributes.MediaSize.NA_LETTER; 3 -> PrintAttributes.MediaSize.NA_LEGAL; 4 -> PrintAttributes.MediaSize.ISO_A3; else -> PrintAttributes.MediaSize.ISO_A4 }

    fun print(context: Context, name: String, pdf: ByteArray, pages: Int, page: Int = 0) {
        // Only the page itself may print, not a dialog over it
        val manager = (context.findActivity() ?: context).getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (manager == null) { islamToast(context, t("This phone cannot print.", "এই ফোনে প্রিন্টের সুবিধা নেই।")); return }
        try {
            manager.print("OneMate $name", object : PrintDocumentAdapter() {
                override fun onLayout(old: PrintAttributes?, new: PrintAttributes, stop: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
                    if (stop?.isCanceled == true) callback.onLayoutCancelled()
                    else callback.onLayoutFinished(PrintDocumentInfo.Builder("$name.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(pages).build(), old != new)
                }
                override fun onWrite(wanted: Array<out PageRange>?, to: ParcelFileDescriptor, stop: CancellationSignal?, callback: WriteResultCallback) {
                    try { FileOutputStream(to.fileDescriptor).use { it.write(pdf) }; callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) } catch (ex: java.io.IOException) { callback.onWriteFailed(ex.message) }
                }
            }, PrintAttributes.Builder().setMediaSize(size(page)).build())
        } catch (ex: RuntimeException) { islamToast(context, t("The print page could not be opened.", "প্রিন্টের পেজ খোলা যায়নি।")) }
    }
}
