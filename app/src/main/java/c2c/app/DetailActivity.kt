package c2c.app

import rules.*
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import c2c.app.databinding.ActivityDetailBinding
import kotlinx.coroutines.launch

class DetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDetailBinding
    private var itemId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // S06 step 1: set itemId from the extra named item_id, with -1 if it's missing.

        binding.saveButton.setOnClickListener {
            // launch lets slow work wait without freezing the screen. Leave it as it is.
            lifecycleScope.launch {
                val store = (application as App).store
                // S10 step 4: a rule's two lines go here, above the save.
                // S06 step 4: mark this record as saved, then change the button's text to Saved.
            }
        }

        // binding.visitsLine.isVisible = true                   // S14 step 2: C, 1 of 2
        // binding.visitsLine.text = "Opened 0 times"            // S14 step 2: C, 2 of 2
        lifecycleScope.launch {
            val store = (application as App).store
            // S14 step 3, extension C: add a visit, then show how many there are in visitsLine.
        }
    }

    override fun onResume() {
        super.onResume()
        // launch lets slow work wait without freezing the screen. Leave it as it is.
        lifecycleScope.launch {
            val item = (application as App).store.get(itemId)
            if (item == null) {
                finish()
                return@launch
            }
            show(item)
        }
    }

    private fun show(item: Item) {
        title = item.name
        binding.detailName.text = item.name
        binding.detailBlurb.text = item.blurb
        binding.detailCategory.text = item.category
        binding.detailNumber.text = getString(R.string.number_line, item.number, Words.numberLabel(item.number))
        binding.saveButton.text = getString(if (item.saved) R.string.saved else R.string.save)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.detail_menu, menu)
        // menu.findItem(R.id.action_delete).isVisible = true    // S14 step 2: A, 1 of 2
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_delete) {
            // askDelete()                                       // S14 step 2: A, 2 of 2
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    /** Extension A: asks first. A tap on Yes runs deleteThis. */
    private fun askDelete() {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_question, Words.one))
            .setPositiveButton(R.string.yes) { _, _ -> deleteThis() }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun deleteThis() {
        lifecycleScope.launch {
            val store = (application as App).store
            // S14 step 3, extension A: remove this record from the store, then close this screen.
        }
    }
}
