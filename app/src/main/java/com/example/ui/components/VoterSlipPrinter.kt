package com.example.ui.components

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.Voter
import com.example.model.toBanglaDigits

private fun String.escapeHtml(): String =
    replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

fun printVoterSlip(context: Context, voter: Voter) {
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val jobName = "Voter_Slip_${voter.voterNo.ifBlank { voter.serialNo.toString() }}"
            val adapter = webView.createPrintDocumentAdapter(jobName)
            printManager.print(
                jobName,
                adapter,
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A5)
                    .build(),
            )
        }
    }

    val motherRow = voter.motherName?.takeIf { it.isNotBlank() }?.let {
        """<tr><td class="label">মাতা</td><td>${it.escapeHtml()}</td></tr>"""
    }.orEmpty()
    val occupationRow = voter.occupation.takeIf { it.isNotBlank() }?.let {
        """<tr><td class="label">পেশা</td><td>${it.escapeHtml()}</td></tr>"""
    }.orEmpty()
    val paraHouse = if (voter.houseName.isNotBlank() && voter.houseName != "—") {
        "${voter.para} — ${voter.houseName}"
    } else {
        voter.para.ifBlank { voter.voterArea }
    }

    val html = """
        <!DOCTYPE html>
        <html lang="bn">
        <head>
          <meta charset="utf-8" />
          <style>
            body { font-family: sans-serif; color: #13201b; margin: 20px; }
            .card { border: 2px solid #0b5d47; border-radius: 12px; padding: 18px; max-width: 480px; }
            .header { border-bottom: 2px dashed #0b5d47; padding-bottom: 10px; margin-bottom: 12px; text-align: center; }
            .title { color: #0b5d47; font-size: 20px; font-weight: bold; margin: 0; }
            .sub { color: #445950; font-size: 13px; margin-top: 4px; }
            .serial { background: #d2ece3; color: #063b2d; font-size: 22px; font-weight: bold; padding: 8px 14px; border-radius: 8px; display: inline-block; margin: 8px 0; }
            table { width: 100%; border-collapse: collapse; margin-top: 8px; }
            td { padding: 6px 4px; border-bottom: 1px solid #e2ece6; font-size: 14px; vertical-align: top; }
            td.label { color: #445950; width: 38%; font-weight: bold; }
            .footer { margin-top: 14px; font-size: 11px; color: #5b6e66; text-align: center; border-top: 1px solid #d9e6df; padding-top: 8px; }
          </style>
        </head>
        <body>
          <div class="card">
            <div class="header">
              <p class="title">৩ নং ওয়ার্ড মেম্বার নির্বাচন</p>
              <p class="sub">নাংলা ইউনিয়ন • মেলান্দহ, জামালপুর (তথ্য সহায়তা মাত্র)</p>
              <div class="serial">ক্রমিক নং: ${voter.serialNo.toBanglaDigits().escapeHtml()}</div>
            </div>
            <table>
              <tr><td class="label">ভোটারের নাম</td><td>${voter.fullName.escapeHtml()}</td></tr>
              <tr><td class="label">ভোটার নম্বর</td><td>${voter.voterNo.toBanglaDigits().escapeHtml()}</td></tr>
              <tr><td class="label">পিতা/স্বামী</td><td>${voter.fatherOrHusbandName.escapeHtml()}</td></tr>
              $motherRow
              $occupationRow
              <tr><td class="label">পাড়া / বাড়ি</td><td>${paraHouse.escapeHtml()}</td></tr>
              <tr><td class="label">ভোটার এলাকা</td><td><strong>${voter.pollingCenter.escapeHtml()}</strong></td></tr>
              <tr><td class="label">তালিকা</td><td>${voter.boothNo.escapeHtml()}</td></tr>
              <tr><td class="label">লিঙ্গ ও বয়স</td><td>${voter.parsedGender().banglaLabel.escapeHtml()}, ${voter.age.toBanglaDigits().escapeHtml()} বছর</td></tr>
            </table>
            <div class="footer">
              এটি কোনো সরকারি ব্যালট বা ভোটদানের প্রমাণপত্র নয়। ভোটকেন্দ্রে যেতে সহায়ক তথ্য স্লিপ হিসেবে ব্যবহৃত।
            </div>
          </div>
        </body>
        </html>
    """.trimIndent()

    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}
