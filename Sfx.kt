package tn.cvix.menu

import android.content.Context
import android.media.MediaPlayer

object Sfx {
    fun play(ctx: Context, name: String) {
        val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
        if (id == 0) return
        runCatching {
            val afd = ctx.resources.openRawResourceFd(id) ?: return
            MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { it.release() }
                prepare()
                start()
            }
        }
    }
}
