package client

import client.math.V2
import client.math.dirToVec
import common.bmap.Entity
import common.bmap.TerrainTile
import common.isForest
import common.isWater
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.Named

@AssistedInject
class ShellImpl(
    @param:Named("Sound.HitTerrain")
    private val hitTerrainAudioManager: AudioManager,
    @param:Named("Sound.HitTree")
    private val hitTreeAudioManager: AudioManager,
    game: Game,
    @Assisted startPosition: V2,
    @Assisted override val bearing: Float,
    @Assisted private val fromBoat: Boolean,
    @Assisted private val sightRange: Float,
    private val explosionFactory: ExplosionImpl.Factory,
) : AbstractGameProcess(), Shell, Game by game {
    @AssistedFactory
    interface Factory {
        fun create(
            startPosition: V2,
            bearing: Float,
            fromBoat: Boolean,
            sightRange: Float,
        ): ShellImpl
    }

    companion object {
        private const val SHELL_VEL: Float = 7f
        private const val LEAD = 1f / 2f
    }

    private val direction: V2 = dirToVec(bearing)

    override var position: V2 = startPosition.add(direction.scale(LEAD))
        private set

    override val consumer: Consumer<Tick> = consumer {
        var timer: Float = (sightRange - LEAD) / SHELL_VEL
        while (true) {
            val tick = next()
            val delta = timer.coerceIn(0f, tick.delta)
            position = position.add(direction.scale((SHELL_VEL * delta)))
            timer -= delta
            val col = position.x.toInt()
            val row = position.y.toInt()
            val entity = bmap.getEntity(col, row)
            if ((fromBoat && entity.isShore(owner.int)) || entity.isShellable(owner.int)) {
                when (entity) {
                    is Entity.Pill -> {
                        pillDamage(bmap.pills.indexOfFirst { it === entity.ref })
                        tick.remove()
                        tick.add(explosionFactory.create(V2.create(col + .5f, row + .5f)))
                        hitTerrainAudioManager.play()
                        return@consumer
                    }

                    is Entity.Base -> {
                        baseDamage(bmap.bases.indexOfFirst { it === entity.ref })
                        tick.remove()
                        tick.add(explosionFactory.create(V2.create(col + .5f, row + .5f)))
                        hitTerrainAudioManager.play()
                        return@consumer
                    }

                    is Entity.Terrain -> {
                        // only damage road if it is a bridge
                        if (entity.terrain != TerrainTile.Road ||
                            ((bmap[col - 1, row].isWater() && bmap[col + 1, row].isWater()) ||
                                    ((bmap[col, row - 1].isWater() && bmap[col, row + 1].isWater())))
                        ) {
                            terrainDamage(col, row)
                        }
                        tick.remove()
                        tick.add(explosionFactory.create(V2.create(col + .5f, row + .5f)))
                        if (entity.terrain.isForest()) {
                            hitTreeAudioManager.play()
                        } else {
                            hitTerrainAudioManager.play()
                        }
                        return@consumer
                    }
                }
            } else if (timer <= 0f) {
                tick.remove()
                tick.add(explosionFactory.create(position))
                return@consumer
            }
        }
    }
}
