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
import android.widget.TextView
import kotlin.random.Random

class AutoTyperService : InputMethodService() {

    private val handler = Handler(Looper.getMainLooper())
    private var isTyping = false
    private var tvStatus: TextView? = null

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)

        tvStatus = view.findViewById(R.id.tvStatus)
        val btnType = view.findViewById<Button>(R.id.btnType)
        val btnStop = view.findViewById<Button>(R.id.btnStop)
        val btnSwitch = view.findViewById<Button>(R.id.btnSwitch)
        val btnEnter = view.findViewById<Button>(R.id.btnEnter)

        btnType.setOnClickListener { startTypingFromClipboard() }
        btnStop.setOnClickListener { stopTyping() }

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

        isTyping = true
        tvStatus?.text = "입력 중... (${clipText.length}자)"
        typeNextChar(ic, clipText, 0)
    }

    private fun typeNextChar(ic: android.view.inputmethod.InputConnection, text: String, index: Int) {
        if (!isTyping || index >= text.length) {
            isTyping = false
            tvStatus?.text = "완료! (${text.length}자 입력됨)"
            return
        }

        val ch = text[index].toString()

        if (ch == "\n") {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        } else {
            ic.commitText(ch, 1)
        }

        var delayMs = Random.nextLong(40L, 111L)
        if (ch == " " || ch == "." || ch == ",") {
            delayMs += Random.nextLong(60L, 150L)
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
