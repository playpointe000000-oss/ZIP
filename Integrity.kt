package tn.cvix.menu

object Integrity {
    private const val DEBUGGER = 1
    private const val HOOK = 2
    private const val ROOT = 4

    fun flags(): Int = runCatching { Native.integrityFlags() }.getOrDefault(0)
    fun debugger() = flags() and DEBUGGER != 0
    fun hooked() = flags() and HOOK != 0
    fun rooted() = flags() and ROOT != 0
}
