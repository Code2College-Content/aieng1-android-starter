package c2c.app

import rules.*
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import c2c.app.databinding.ActivityHomeBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private var savedOnlyOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val app = application as App
        title = app.product.name
        binding.tagline.text = app.product.tagline
        supportActionBar?.setBackgroundDrawable(ColorDrawable(Color.parseColor(Words.theme.accent)))
        binding.root.setBackgroundColor(Color.parseColor(Words.theme.surface))
        binding.addButton.setOnClickListener { startActivity(Intent(this, AddActivity::class.java)) }
        binding.savedSwitch.text = getString(R.string.saved_only, Words.theme.mySavedList)
        binding.savedSwitch.setOnCheckedChangeListener { _, on ->
            savedOnlyOn = on
            load()
        }
        binding.tryAgain.setOnClickListener { load() }

        // binding.searchBox.isVisible = true                    // S14 step 2: B, 1 of 2
        // binding.searchBox.doAfterTextChanged { load() }       // S14 step 2: B, 2 of 2
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    fun load() {
        // launch lets slow work wait without freezing the screen. Leave it as it is.
        lifecycleScope.launch {
            val store = (application as App).store
            val text = binding.searchBox.text.toString()
            try {
                DevSwitches.maybeFailRead()
                // S14 step 3, extension B: while text is typed, ask for the rows that match text.
                val items = if (text.isNotEmpty()) store.all()
                else if (savedOnlyOn) store.saved()
                else store.all()
                show(items, store.savedCount())
                // S14 step 3, extension B: while text is typed, set the count line here, after show.
                showCounts(store.countByCategory())
                // S15 step 2: hide loadError and tryAgain again here.
            } catch (e: Exception) {
                if (e is CancellationException) throw e // this screen is closing, so nothing went wrong
                Log.e("C2C", "Home couldn't read its records", e) // the details, for you, in Logcat
                // S15 step 2: take out the line below, and show loadError and tryAgain in its place.
                throw e
            }
        }
    }

    private fun show(items: List<Item>, savedCount: Int) {
        binding.countLine.text = countLabel(items.size, Words.one, Words.many)
        binding.savedLine.text = savedLine(savedCount, Words.savedList)
        binding.list.isVisible = items.isNotEmpty()
        binding.list.adapter = ItemAdapter(items) { id -> openDetail(id) }
        // Picks the sentence for an empty list: no match, nothing saved, or no records at all.
        binding.emptyMessage.text = if (binding.searchBox.text.isNotEmpty()) getString(R.string.empty_search)
        else if (savedOnlyOn) getString(R.string.empty_saved)
        else getString(R.string.empty_all, Words.many)
        // S15 step 1: show emptyMessage here when items has no rows.
    }

    private fun showCounts(counts: List<Pair<String, Int>>) {
        binding.categoryLine.isVisible = counts.isNotEmpty()
        binding.categoryLine.text = counts.joinToString(", ") { (category, n) -> "$category $n" }
    }

    fun openDetail(id: Int) {
        // S06 step 1: open DetailActivity and send it this id, under the name item_id.
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.home_menu, menu)
        val debug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        menu.findItem(R.id.action_break_read).isVisible = debug
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_break_read) {
            DevSwitches.breakNextRead = true
            load()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
