package c2c.app

import rules.*
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import c2c.app.databinding.RowItemBinding

class ItemAdapter(
    private val items: List<Item>,
    private val onOpen: (Int) -> Unit,
) : RecyclerView.Adapter<ItemAdapter.RowHolder>() {

    class RowHolder(val binding: RowItemBinding) : RecyclerView.ViewHolder(binding.root)

    // Makes one empty row from row_item.xml. The list calls this only a few times and uses the rows again.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowHolder {
        val binding = RowItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RowHolder(binding)
    }

    // S04 step 2: how many rows? The list is called items.
    override fun getItemCount(): Int = 1

    // S04 step 3: fills one row. position is the row the list is asking about.
    override fun onBindViewHolder(holder: RowHolder, position: Int) {
        val item = items.last()
        bindRow(holder.binding, item)
        holder.binding.root.setOnClickListener { onOpen(item.id) }
    }
}
