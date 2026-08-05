package com.lanza.blocker.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.lanza.blocker.R
import com.lanza.blocker.databinding.ActivityPinSetupBinding
import com.lanza.blocker.storage.SecurityPrefs

class PinSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPinSetupBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPinSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSave.setOnClickListener {
            val pin = binding.etPin.text?.toString().orEmpty()
            val confirm = binding.etPinConfirm.text?.toString().orEmpty()

            when {
                pin.length < 4 -> Toast.makeText(this, R.string.pin_too_short, Toast.LENGTH_SHORT).show()
                pin != confirm -> Toast.makeText(this, R.string.pin_mismatch, Toast.LENGTH_SHORT).show()
                else -> {
                    SecurityPrefs.setPin(this, pin)
                    startActivity(Intent(this, FolderListActivity::class.java))
                    finish()
                }
            }
        }
    }
}
