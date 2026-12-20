package client

import client.math.V2
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class ExplosionImpl(
    game: Game,
    @Assisted override val position: V2,
) : AbstractGameProcess(), Explosion, Game by game {
    @AssistedFactory
    interface Factory {
        fun create(position: V2): ExplosionImpl
    }

    override var timer: Float = EXPLOSION_SEC.inWholeMilliseconds.toFloat() / 1000
        private set

    override val consumer: Consumer<Tick> = consumer {
        while (true) {
            val tick: Tick = next()
            val delta = timer.coerceIn(0f, tick.delta)
            timer -= delta
            if (timer <= 0f) {
                tick.remove()
                return@consumer
            }
        }
    }

    companion object {
        val EXPLOSION_SEC: Duration = 1.seconds
    }
}
