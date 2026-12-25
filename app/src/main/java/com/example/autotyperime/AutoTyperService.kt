package com.example.autotyperime

import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import kotlin.random.Random

class AutoTyperService : InputMethodService() {

    private val handler = Handler(Looper.getMainLooper())
    private var isTyping = false
    private var tvStatus: TextView? = null
    private var btnHum: Button? = null
    private var baseDelayMs: Long = 60L // 기본 딜레이 (10 ~ 300ms)
    private var lastCharToType: String = "험" // 기본값 '험'

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)

        tvStatus = view.findViewById(R.id.tvStatus)
        val tvSpeed = view.findViewById<TextView>(R.id.tvSpeed)
        val seekSpeed = view.findViewById<SeekBar>(R.id.seekSpeed)
        val btnType = view.findViewById<Button>(R.id.btnType)
        val btnStop = view.findViewById<Button>(R.id.btnStop)
        btnHum = view.findViewById(R.id.btnHum)
        val btnSwitch = view.findViewById<Button>(R.id.btnSwitch)
        val btnEnter = view.findViewById<Button>(R.id.btnEnter)

        // 슬라이더: progress 0 -> 10ms, progress 290 -> 300ms
        seekSpeed.progress = (baseDelayMs - 10L).toInt()
        tvSpeed.text = "딜레이: ${baseDelayMs}ms"

        seekSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                baseDelayMs = (progress + 10).toLong()
                tvSpeed.text = "딜레이: ${baseDelayMs}ms"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnType.setOnClickListener { startTypingFromClipboard() }
        btnStop.setOnClickListener { stopTyping() }

        // 제외된 마지막 글자(기본 '험') 바로 입력
        btnHum?.setOnClickListener {
            if (lastCharToType == "\n") {
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            } else {
                currentInputConnection?.commitText(lastCharToType, 1)
            }
            tvStatus?.text = "마지막 글자 '$lastCharToType' 입력 완료"
        }

        btnSwitch.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        btnEnter.setOnClickListener {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }

        return view
    }

    private fun startTypingFromClipboard() {
        if (isTyping) return

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()

        if (clipText.isNullOrEmpty()) {
            tvStatus?.text = "클립보드가 비어 있습니다."
            return
        }

        val ic = currentInputConnection ?: run {
            tvStatus?.text = "입력창을 먼저 터치하세요."
            return
        }

        // 마지막 1글자를 저장하고 버튼 텍스트 업데이트
        lastCharToType = clipText.last().toString()
        val displayLabel = when (lastCharToType) {
            " " -> "공백"
            "\n" -> "줄바꿈"
            else -> lastCharToType
        }
        btnHum?.text = displayLabel

        val textToType = if (clipText.length > 1) {
            clipText.dropLast(1)
        } else {
            tvStatus?.text = "1글자만 복사됨 → [$displayLabel] 버튼을 누르세요."
            return
        }

        isTyping = true
        tvStatus?.text = "입력 중... (${textToType.length}자 / 끝: '$displayLabel')"
        typeNextChar(ic, textToType, 0)
    }

    private fun typeNextChar(ic: android.view.inputmethod.InputConnection, text: String, index: Int) {
        if (!isTyping || index >= text.length) {
            isTyping = false
            val displayLabel = if (lastCharToType == " ") "공백" else if (lastCharToType == "\n") "줄바꿈" else lastCharToType
            tvStatus?.text = "완료! [$displayLabel] 버튼을 눌러 마무리하세요."
            return
        }

        val ch = text[index].toString()

        if (ch == "\n") {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        } else {
            ic.commitText(ch, 1)
        }

        // 설정한 딜레이 기준으로 ±30% 랜덤 변동 적용
        val minDelay = (baseDelayMs * 0.7).toLong().coerceAtLeast(10L)
        val maxDelay = (baseDelayMs * 1.3).toLong().coerceAtLeast(minDelay + 1L)
        var delayMs = Random.nextLong(minDelay, maxDelay)

        if (ch == " " || ch == "." || ch == ",") {
            delayMs += Random.nextLong(20L, (baseDelayMs * 0.8).toLong().coerceAtLeast(21L))
        }

        handler.postDelayed({
            typeNextChar(ic, text, index + 1)
        }, delayMs)
    }

    private fun stopTyping() {
        isTyping = false
        handler.removeCallbacksAndMessages(null)
        tvStatus?.text = "중지됨"
    }

    override fun onDestroy() {
        stopTyping()
        super.onDestroy()
    }
}
