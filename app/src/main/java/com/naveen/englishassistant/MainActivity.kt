package com.naveen.englishassistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; setPadding(24, 24, 24, 24) }
        box.addView(TextView(this).apply { text = "Naveen's English Assistant"; textSize = 24f })
        box.addView(TextView(this).apply { text = "Enter your backend HTTPS address. Text is sent only when you tap Correct."; setPadding(0, 16, 0, 12) })
        val url = EditText(this).apply { hint = "https://your-server.example"; setSingleLine(true); setText(getSharedPreferences("config", MODE_PRIVATE).getString("backend_url", "")) }
        box.addView(url)
        box.addView(Button(this).apply { text = "Save backend address"; setOnClickListener { getSharedPreferences("config", MODE_PRIVATE).edit().putString("backend_url", url.text.toString().trim()).apply(); Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show() } })
        box.addView(Button(this).apply { text = "Enable keyboard"; setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } })
        box.addView(Button(this).apply { text = "Choose keyboard"; setOnClickListener { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() } })
        box.addView(TextView(this).apply { text = "Tip: select the text in the app you are using before opening this keyboard, then tap Correct. Review it before tapping Replace."; setPadding(0, 20, 0, 0) })
        setContentView(box)
    }
}
