package id.voltbloom

/** One animation per physical connection, even if multiple broadcasts arrive. */
class ChargeSession {
    enum class Action { SHOW, HIDE, NONE }
    private var connected = false
    var pending = false
        private set

    fun power(plugged: Boolean): Action {
        if (plugged == connected) return Action.NONE
        connected = plugged
        pending = plugged
        return if (plugged) Action.SHOW else Action.HIDE
    }

    fun test() { pending = true }
    fun visible() { pending = false }
    fun dismiss() { pending = false }
}
