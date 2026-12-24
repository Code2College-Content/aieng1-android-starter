package c2c.app

import rules.*
import android.app.Application

class App : Application() {
    lateinit var product: Product
    lateinit var store: Store

    override fun onCreate() {
        super.onCreate()
        val theme = ThemeLoader.theme(this)
        Words.theme = theme
        product = buildProduct(theme, ThemeLoader.mine(this))
        // S08 step 1: change MemoryStore to RoomStore so your data lives in a database on the phone.
        store = MemoryStore(this, product)
    }
}
