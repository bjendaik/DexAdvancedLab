package com.dexadvanced.lab.batterymonitor
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.chargingdisplay.data.DeviceChargingSource
import java.util.Locale

class BatteryActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var source: DeviceChargingSource
    private lateinit var body: LinearLayout
    private lateinit var state: TextView
    private lateinit var readings: TextView
    private lateinit var note: TextView
    private var visible = false
    private var readError = false
    private val tick = object : Runnable {
        override fun run() {
            if (!visible) return
            update()
            if (visible) handler.postDelayed(this, 2_000L)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        source = DeviceChargingSource(applicationContext) { readError = true }
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(0xfff2f5f9.toInt())
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        scroll.addView(body)
        scroll.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            body.setPadding(dp(20)+bars.left, dp(20)+bars.top, dp(20)+bars.right, dp(20)+bars.bottom)
            insets
        }
        label("Battery Monitor", 27, true)
        label("Đọc dữ liệu pin thật • Không cần Shizuku", 14)
        state = label("Đang đọc dữ liệu…", 20, true)
        readings = label("—", 17)
        note = label("", 14)
        label("Công suất là ước tính tại pin, không phải công suất đầu vào củ sạc. Dữ liệu có thể thiếu tùy thiết bị.", 13)
        body.addView(Button(this).apply {
            text = "Làm mới"; isAllCaps = false
            setOnClickListener { if (visible) update() }
        })
        body.addView(Button(this).apply {
            text = "Quay lại DexAdvanced Lab"; isAllCaps = false
            setOnClickListener { finish() }
        })
        setContentView(scroll)
    }
    override fun onResume() {
        super.onResume()
        source.resetTracking()
        visible = true
        handler.removeCallbacks(tick)
        handler.post(tick)
    }
    override fun onPause() {
        visible = false
        handler.removeCallbacks(tick)
        source.resetTracking()
        super.onPause()
    }
    override fun onDestroy() {
        visible = false
        handler.removeCallbacks(tick)
        super.onDestroy()
    }
    private fun update() {
        readError = false
        val s = source.read()
        val e = s.batteryElectrical
        state.text = s.chargingLabel + " · " + s.wattText
        readings.text = listOf(
            "Dung lượng: " + (s.batteryPercent?.let { "$it%" } ?: "—"),
            "Nhiệt độ: " + (s.temperatureC?.let { fmt("%.1f °C", it) } ?: "—"),
            "Điện áp pin: " + (e?.voltageMv?.let { fmt("%.3f V", it / 1000.0) } ?: "—"),
            "Dòng pin tức thời: " + (e?.instantUa?.let { fmt("%+.3f A", it / 1_000_000.0) } ?: "—"),
            "Dòng dùng để ước tính: " + (e?.currentUa?.let { fmt("%+.3f A", it / 1_000_000.0) } ?: "—"),
            "Công suất tại pin: " + s.wattText,
            "Thời gian sạc còn lại: " + (s.minutesRemaining?.let { "$it phút" } ?: "—")
        ).joinToString("\n\n")
        note.text = listOfNotNull(s.sourceLabel, e?.currentMethod?.label, e?.measurementNote,
            if (readError) "Android không cung cấp đủ dữ liệu pin." else null,
            "Làm mới mỗi 2 giây khi màn hình mở. Ngừng đọc khi rời màn hình.").joinToString("\n")
    }
    private fun fmt(pattern: String, value: Double): String = String.format(Locale.US, pattern, value)
    private fun label(value: String, sp: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value; textSize = sp.toFloat(); setTextColor(Color.rgb(23, 37, 58))
        setPadding(0, dp(8), 0, dp(8))
        if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        body.addView(this)
    }
    private fun dp(n: Int): Int = (n * resources.displayMetrics.density + 0.5f).toInt()
}
