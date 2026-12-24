package c2c.app

import rules.*
import androidx.core.view.isVisible
import c2c.app.databinding.RowItemBinding

// This function fills one row with one record.
// Your option's label for a number, like "times missed", is Words.numberLabel(item.number).
// It gives "time missed" when the number is 1.
fun bindRow(binding: RowItemBinding, item: Item) {
    binding.itemName.text = item.name
    // S03 step 2: show the category here.
    binding.itemSaved.isVisible = item.saved
}
