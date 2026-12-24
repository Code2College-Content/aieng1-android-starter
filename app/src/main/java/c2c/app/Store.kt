package c2c.app

import rules.*
import android.content.Context
import c2c.app.data.AppDatabase
import c2c.app.data.ItemRow
import c2c.app.data.VisitRow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Where the screens get their records. Every function is suspend, so nothing changes when the database arrives. */
interface Store {
    suspend fun all(): List<Item>
    suspend fun saved(): List<Item>
    suspend fun get(id: Int): Item?
    suspend fun add(item: Item): Item
    suspend fun setSaved(id: Int, saved: Boolean)
    suspend fun savedCount(): Int
    suspend fun countByCategory(): List<Pair<String, Int>>

    // For the three extensions.
    suspend fun delete(id: Int)
    suspend fun update(item: Item)
    suspend fun search(text: String): List<Item>
    suspend fun addVisit(itemId: Int)
    suspend fun countVisits(itemId: Int): Int
}

/** Keeps the records in a variable. Gone when the app closes. */
class MemoryStore(context: Context, product: Product) : Store {
    private val items = product.items.toMutableList()
    private val visits = mutableListOf<Int>()

    override suspend fun all(): List<Item> = items.sortedBy { it.id }
    override suspend fun saved(): List<Item> = savedOnly(all())
    override suspend fun get(id: Int): Item? = items.firstOrNull { it.id == id }
    override suspend fun add(item: Item): Item {
        val added = item.copy(id = (items.maxOfOrNull { it.id } ?: 0) + 1)
        items.add(added)
        return added
    }
    override suspend fun setSaved(id: Int, saved: Boolean) {
        val i = items.indexOfFirst { it.id == id }
        if (i >= 0) items[i] = items[i].copy(saved = saved)
    }
    override suspend fun savedCount(): Int = saved().size
    // Counting is the database's job (session 13), so the memory store doesn't count.
    override suspend fun countByCategory(): List<Pair<String, Int>> = emptyList()
    override suspend fun delete(id: Int) { items.removeAll { it.id == id } }
    override suspend fun update(item: Item) {
        val i = items.indexOfFirst { it.id == item.id }
        if (i >= 0) items[i] = items[i].copy(name = item.name, blurb = item.blurb, category = item.category, number = item.number)
    }
    override suspend fun search(text: String): List<Item> = all().filter { it.name.contains(text, ignoreCase = true) }
    override suspend fun addVisit(itemId: Int) { visits.add(itemId) }
    override suspend fun countVisits(itemId: Int): Int = visits.count { it == itemId }
}

/** Keeps the records in a Room database in the app's own storage. Still there after the app closes. */
class RoomStore(context: Context, private val product: Product) : Store {
    private val db = AppDatabase.get(context)
    private val dao = db.items()
    private val seedLock = Mutex()
    private var seeded = false

    /** The first time the app opens, the database is filled with your option's records and yours. */
    private suspend fun ready() {
        seedLock.withLock {
            if (!seeded) {
                if (dao.count() == 0) dao.insertAll(product.items.map { ItemRow.from(it) })
                seeded = true
            }
        }
    }

    override suspend fun all(): List<Item> { ready(); return dao.getAll().map { it.toItem() } }
    override suspend fun saved(): List<Item> { ready(); return dao.getSaved().map { it.toItem() } }
    override suspend fun get(id: Int): Item? { ready(); return dao.get(id)?.toItem() }
    override suspend fun add(item: Item): Item {
        ready()
        val id = dao.insert(ItemRow.from(item.copy(id = 0)))
        return item.copy(id = id.toInt())
    }
    override suspend fun setSaved(id: Int, saved: Boolean) { ready(); dao.setSaved(id, saved) }
    override suspend fun savedCount(): Int = saved().size
    override suspend fun countByCategory(): List<Pair<String, Int>> {
        ready()
        return dao.countByCategory().map { it.category to it.n }
    }
    override suspend fun delete(id: Int) { ready(); dao.delete(id) }
    override suspend fun update(item: Item) {
        ready()
        dao.update(item.id, item.name, item.blurb, item.category, item.number)
    }
    override suspend fun search(text: String): List<Item> { ready(); return dao.search(text).map { it.toItem() } }
    override suspend fun addVisit(itemId: Int) { db.visits().insert(VisitRow(0, itemId, System.currentTimeMillis())) }
    override suspend fun countVisits(itemId: Int): Int = db.visits().countVisits(itemId)
}
