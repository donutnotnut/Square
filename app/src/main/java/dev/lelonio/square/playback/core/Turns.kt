package dev.lelonio.square.playback.core

/**
 * Which of two voices is heard, Soloist's or a file of this phone's, and what
 * each is told. See docs/playback-core.md.
 *
 * Soloist has the only queue. Whatever song it is on is the song: streamed by
 * Soloist, or, kept on this phone, played from its file while Soloist waits on
 * it, paused. The end of a file is Soloist's next.
 *
 * A pure function: a state and an event give a state and commands.
 */
object Turns {

    data class State(
        /** The song Soloist is on, and which time it changed song. */
        val uri: String? = null,
        val serial: Int = -1,
        /** The song is played from its file, Soloist waiting on it. */
        val file: Boolean = false,
        /** Soloist plays silently in lockstep with the file so Spotify Connect stays live. */
        val synced: Boolean = false,
        /** Soloist has been seen in the state last asked of it: a change after this came from another device. */
        val held: Boolean = false,
        /** The listener wants music. */
        val want: Boolean = false,
        /** The file ended, or was skipped, and Soloist has not said its next song yet. */
        val moving: Boolean = false,
        val repeatOne: Boolean = false,
        /** A song whose file would not play: streamed instead. */
        val broken: String? = null,
    )

    sealed interface Event {
        /** Soloist's word: the song it is on, [serial] counting its changes of song. */
        data class Soloist(val uri: String?, val serial: Int, val playing: Boolean) : Event
        data class FileEnded(val uri: String) : Event
        data class FileFailed(val uri: String) : Event
        data object Play : Event
        data object Pause : Event
        data object Next : Event
        /** [positionMs] into the song heard: well into it, previous is its start. */
        data class Previous(val positionMs: Long) : Event
        data class Seek(val positionMs: Long) : Event
        data class RepeatOne(val on: Boolean) : Event
    }

    sealed interface Command {
        data object SoloistPlay : Command
        data object SoloistPause : Command
        data object SoloistNext : Command
        data object SoloistPrevious : Command
        data class SoloistSeek(val positionMs: Long) : Command
        /** Whatever Soloist sends is thrown away, or heard again. */
        data class SoloistHeard(val heard: Boolean) : Command
        data class FileLoad(val uri: String, val play: Boolean) : Command
        data object FilePlay : Command
        data object FilePause : Command
        data object FileStop : Command
        data class FileSeek(val positionMs: Long) : Command
    }

    data class Step(val state: State, val commands: List<Command> = emptyList())

    /** Below this, previous is the song before; above, the start of this one. */
    const val RESTART_AFTER_MS = 3_000L

    /** [onPhone] says whether a song is played from a file here; [sync] keeps Soloist playing silently for Connect. */
    fun step(
        state: State,
        event: Event,
        sync: Boolean = false,
        onPhone: (String) -> Boolean,
    ): Step = when (event) {
        is Event.Soloist -> soloist(state, event, onPhone, sync)
        is Event.FileEnded -> when {
            !state.file || state.moving || event.uri != state.uri -> Step(state)
            state.repeatOne -> Step(
                state,
                listOfNotNull(
                    Command.FileLoad(event.uri, state.want),
                    if (state.synced) Command.SoloistSeek(0) else null,
                ),
            )
            else -> Step(state.copy(moving = true), listOf(Command.SoloistNext))
        }
        is Event.FileFailed -> when {
            !state.file || event.uri != state.uri -> Step(state)
            // A file only this phone has cannot be streamed: the next song.
            event.uri.startsWith(LOCAL) -> Step(state.copy(moving = true), listOf(Command.FileStop, Command.SoloistNext))
            else -> Step(
                state.copy(file = false, synced = false, held = false, broken = event.uri),
                listOf(Command.FileStop, Command.SoloistHeard(true)) +
                    if (state.want) listOf(Command.SoloistPlay) else emptyList(),
            )
        }
        // Between two songs there is nothing to play or pause yet: what is
        // wanted is told to the next one as it comes.
        Event.Play -> when {
            state.moving -> Step(state.copy(want = true))
            state.file && state.synced -> Step(
                state.copy(want = true, held = false),
                listOf(Command.FilePlay, Command.SoloistPlay),
            )
            else -> Step(
                state.copy(want = true),
                listOf(if (state.file) Command.FilePlay else Command.SoloistPlay),
            )
        }
        Event.Pause -> when {
            state.moving -> Step(state.copy(want = false))
            state.file && state.synced -> Step(
                state.copy(want = false, held = false),
                listOf(Command.FilePause, Command.SoloistPause),
            )
            else -> Step(
                state.copy(want = false),
                listOf(if (state.file) Command.FilePause else Command.SoloistPause),
            )
        }
        // Soloist starts the song it skips to, paused before or not, as
        // Spotify's app does: a skip is a play.
        Event.Next -> skip(state, Command.SoloistNext)
        is Event.Previous -> when {
            event.positionMs > RESTART_AFTER_MS -> step(state, Event.Seek(0), sync, onPhone)
            else -> skip(state, Command.SoloistPrevious)
        }
        is Event.Seek -> Step(
            state,
            when {
                state.file && state.synced -> listOf(Command.FileSeek(event.positionMs), Command.SoloistSeek(event.positionMs))
                state.file -> listOf(Command.FileSeek(event.positionMs))
                else -> listOf(Command.SoloistSeek(event.positionMs))
            },
        )
        is Event.RepeatOne -> Step(state.copy(repeatOne = event.on))
    }

    private fun skip(state: State, to: Command) = Step(
        state.copy(want = true, moving = state.file),
        if (state.file) listOf(Command.FileStop, to) else listOf(to),
    )

    private fun soloist(state: State, said: Event.Soloist, onPhone: (String) -> Boolean, sync: Boolean): Step {
        val uri = said.uri ?: return Step(state)
        if (said.serial != state.serial || uri != state.uri) {
            val broken = state.broken.takeIf { it == uri }
            // Moved on from a file, the listener still wants music; moved from
            // elsewhere (another device), what Soloist does is what is wanted.
            val want = if (state.file || state.moving) state.want else said.playing || state.want
            val next = State(uri, said.serial, want = want, repeatOne = state.repeatOne, broken = broken)
            if (onPhone(uri) && broken == null) {
                val synced = sync && !uri.startsWith(LOCAL)
                if (synced) {
                    val soloistCmd = when {
                        want && !said.playing -> listOf(Command.SoloistPlay)
                        !want && said.playing -> listOf(Command.SoloistPause)
                        else -> emptyList()
                    }
                    return Step(
                        next.copy(file = true, synced = true, held = said.playing == want),
                        listOf(Command.SoloistHeard(false)) + soloistCmd + Command.FileLoad(uri, want),
                    )
                }
                return Step(
                    next.copy(file = true, synced = false, held = !said.playing),
                    listOf(Command.SoloistHeard(false)) +
                        (if (said.playing) listOf(Command.SoloistPause) else emptyList()) +
                        Command.FileLoad(uri, want),
                )
            }
            if (!state.file) return Step(next)
            return Step(
                next,
                listOf(Command.FileStop, Command.SoloistHeard(true)) +
                    when {
                        // It starts by itself after a skip, once loaded.
                        !want -> listOf(Command.SoloistPause)
                        !said.playing -> listOf(Command.SoloistPlay)
                        else -> emptyList()
                    },
            )
        }
        // The same song. Streamed, its play and pause are the listener's, from
        // whatever device.
        if (!state.file) return Step(state.copy(want = said.playing))
        // On its way to the next song: it says it plays before it says what.
        if (state.moving) return Step(state)
        if (state.synced) {
            // Once Soloist has reached the play/pause state this phone asked for,
            // any opposite report came from another Spotify Connect device (e.g. PC).
            if (said.playing == state.want) return Step(state.copy(held = true))
            if (!state.held) return Step(state)
            return Step(
                state.copy(want = said.playing, held = true),
                listOf(if (said.playing) Command.FilePlay else Command.FilePause),
            )
        }
        if (!said.playing) return Step(state.copy(held = true))
        // Soloist playing on a file's song: still starting when it was told to
        // wait, or, once it was waiting, a play pressed on another device.
        return if (state.held) {
            Step(state.copy(held = false, want = true), listOf(Command.SoloistPause, Command.FilePlay))
        } else {
            Step(state, listOf(Command.SoloistPause))
        }
    }

    private const val LOCAL = "spotify:local:"
}
