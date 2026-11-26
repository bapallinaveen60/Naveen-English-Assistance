package com.naveen.englishassistant

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class AssistantImeService : InputMethodService() {
    private val executor = Executors.newSingleThreadExecutor()
    private var status: TextView? = null
    private var corrected: String? = null
    private val navy = Color.rgb(29, 41, 57)

    override fun onCreateInputView(): View {
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(12, 10, 12, 10); setBackgroundColor(Color.rgb(238, 242, 247)) }
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val brand = TextView(this).apply { text = "Naveen's English Assistant"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(navy) }
        status = TextView(this).apply { text = "Select text, then tap Correct"; textSize = 12f; setTextColor(Color.DKGRAY); setPadding(0, 7, 0, 7) }
        val fix = Button(this).apply { text = "Correct"; setOnClickListener { requestCorrection() } }
        val replace = Button(this).apply { text = "Replace"; isEnabled = false; setOnClickListener { replaceSelection() }; tag = "replace" }
        bar.addView(brand, LinearLayout.LayoutParams(0, -2, 1f)); bar.addView(fix); bar.addView(replace)
        panel.addView(bar); panel.addView(status)
        val keys = listOf("qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫")
        keys.forEach { row ->
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, 2, 0, 2) }
            row.forEach { ch ->
                val b = Button(this).apply { text = ch.toString(); textSize = 16f; minWidth = 0; setPadding(0, 0, 0, 0); setOnClickListener { typeKey(ch) } }
                line.addView(b, LinearLayout.LayoutParams(0, 48, 1f).apply { setMargins(2, 0, 2, 0) })
            }
            panel.addView(line)
        }
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        listOf("?123", ",", "English", ".", "↵").forEach { label ->
            val b = Button(this).apply { text = label; minWidth = 0; setOnClickListener { when(label) { "English" -> typeText(" "); "↵" -> currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER)); else -> typeText(label) } } }
            bottom.addView(b, LinearLayout.LayoutParams(0, 48, if(label == "English") 3f else 1f).apply { setMargins(2, 0, 2, 0) })
        }
        panel.addView(bottom)
        return panel
    }

    private fun typeKey(ch: Char) {
        val ic = currentInputConnection ?: return
        when (ch) {
            '⌫' -> ic.deleteSurroundingText(1, 0)
            '⇧' -> Unit
            else -> ic.commitText(ch.toString(), 1)
        }
    }
    private fun typeText(s: String) { currentInputConnection?.commitText(s, 1) }

    private fun requestCorrection() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString()?.trim().orEmpty()
        if (selected.isEmpty()) { status?.text = "Select the sentence in the app first"; return }
        status?.text = "Correcting selected text…"
        executor.execute {
            try {
                val base = getSharedPreferences("config", MODE_PRIVATE).getString("backend_url", "")!!.trim().trimEnd('/')
                if (base.isBlank()) throw IllegalStateException("Set your backend URL in the companion app first")
                val conn = (URL("$base/correct").openConnection() as HttpURLConnection).apply { requestMethod = "POST"; connectTimeout = 15000; readTimeout = 45000; doOutput = true; setRequestProperty("Content-Type", "application/json") }
                conn.outputStream.use { it.write(JSONObject().put("text", selected).put("style", "natural").toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                if (conn.responseCode !in 200..299) throw IllegalStateException("Backend error ${conn.responseCode}")
                val result = JSONObject(body).getString("corrected").trim()
                if (result.isEmpty()) throw IllegalStateException("The model returned an empty correction")
                corrected = result
                post { status?.text = "Ready. Tap Replace to use the correction."; (currentInputView as? LinearLayout)?.let { findReplace(it)?.isEnabled = true } }
            } catch (e: Exception) { post { status?.text = e.message ?: "Could not reach correction service" } }
        }
    }
    private fun findReplace(view: LinearLayout): Button? {
        val bar = view.getChildAt(0) as? LinearLayout ?: return null
        for (i in 0 until bar.childCount) (bar.getChildAt(i) as? Button)?.let { if (it.text == "Replace") return it }
        return null
    }
    private fun replaceSelection() {
        val value = corrected ?: return
        val ic: InputConnection = currentInputConnection ?: return
        if (ic.getSelectedText(0) == null) { status?.text = "Select the original text again, then tap Replace"; return }
        ic.commitText(value, 1); corrected = null; status?.text = "Replaced selected text"
        (currentInputView as? LinearLayout)?.let { findReplace(it)?.isEnabled = false }
    }
    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }
}
