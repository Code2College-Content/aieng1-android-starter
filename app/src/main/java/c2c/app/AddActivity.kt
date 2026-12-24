package c2c.app

import rules.*
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import c2c.app.databinding.ActivityAddBinding
import kotlinx.coroutines.launch

class AddActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBinding.inflate(layoutInflater)
        setContentView(binding.root)
        title = getString(R.string.add_title, Words.one)
        binding.categoryBox.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, Words.categories)
        binding.numberLabel.text = Words.numberLabel
        binding.saveButton.setOnClickListener { onSaveClicked() }
        // S11 step 1: read the message back from savedInstanceState here.
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // S11 step 1: put the message's text in outState here, under a name you choose.
    }

    fun onSaveClicked() {
        val result = checkEntry(
            binding.nameBox.text.toString(),
            binding.blurbBox.text.toString(),
            binding.categoryBox.selectedItem?.toString() ?: "",
            binding.numberBox.text.toString(),
            Words.categories,
        )
        when (result) {
            is Accepted -> {
                // Stores the new record, then closes this screen.
                // launch lets slow work wait without freezing the screen. Leave it as it is.
                lifecycleScope.launch {
                    val store = (application as App).store
                    store.add(result.item)
                    finish()
                }
            }
            is Refused -> {
                // S05 step 4: make this line show the reason that came back with result.
                binding.message.text = getString(R.string.coming_s05)
            }
        }
    }
}
