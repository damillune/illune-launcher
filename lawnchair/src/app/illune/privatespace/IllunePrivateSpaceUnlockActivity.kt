package app.illune.privatespace

import android.app.Activity
import android.os.Bundle

/** Opened by the private space search result: asks the system to unlock it, then goes away. */
class IllunePrivateSpaceUnlockActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IllunePrivateSpace.unlock(this)
        finish()
    }
}
