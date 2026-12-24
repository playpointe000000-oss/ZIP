package tn.cvix.menu

object Native {
    init { System.loadLibrary("cvix") }
    external fun checkCert(actual: String): Boolean
    external fun integrityFlags(): Int
    external fun startDaemon(pid: Int, shmPath: String, helperPath: String): Int
    external fun read(addr: Long, size: Int): ByteArray?
    external fun stop()
}
