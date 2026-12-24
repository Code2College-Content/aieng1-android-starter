package c2c.app

import rules.*
import java.io.IOException

/** For development only: causes one failed read, so you can see what the app does when a read fails. */
object DevSwitches {
    @Volatile var breakNextRead = false

    fun maybeFailRead() {
        if (breakNextRead) {
            breakNextRead = false
            throw IOException("The next read was broken on purpose (dev).")
        }
    }
}
