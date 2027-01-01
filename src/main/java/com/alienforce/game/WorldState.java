package com.alienforce.game;

import com.alienforce.assets.SoundEffectKey;
import com.alienforce.assets.SoundLoopKey;
import com.alienforce.assets.SoundManager;
import com.alienforce.entities.Alien;
import com.alienforce.entities.Asteroid;
import com.alienforce.entities.Explosion;
import com.alienforce.entities.GameObject;
import com.alienforce.entities.Planet;
import com.alienforce.entities.Player;
import com.alienforce.entities.SelfDefendable;
import com.alienforce.entities.Updatable;
import com.alienforce.entities.amo.Bullet;
import com.alienforce.game.spawner.AlienSpawner;
import com.alienforce.game.spawner.AsteroidSpawner;
import com.alienforce.game.spawner.BossAlienSpawner;
import com.alienforce.game.spawner.Spawner;
import com.alienforce.input.InputHandler;
import com.alienforce.leaderboard.GameStore;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.AlienConstants;
import com.alienforce.utils.Constants;
import com.alienforce.utils.GameLevel;
import com.alienforce.utils.Settings;
import java.awt.Color;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.Getter;

/// Maintains game entities, input, spawning, collisions, and level progression.
public class WorldState {

    @Getter
    private final Player player;
    private final Generate<Asteroid> asteroidGenerator;
    private final Generate<Alien> alienGenerator;
    private final Generate<Alien> bossAlienGenerator;
    private final InputHandler inputHandler;
    @Getter
    private final GameStore leaderBoardStore;
    private final long gameStartTime;
    @Getter
    private final Difficulty difficulty;
    public Set<Updatable> backgroundUpdatableObjects;
    public Set<GameObject> explosionObjects;
    public Set<GameObject> backgroundObjects;
    public Set<Updatable> updatableObjects;
    public Set<GameObject> objects;
    private boolean lastIsPressedState = false;
    @Getter
    private boolean isPaused = false;
    private int level;
    private int lastLevel = 0;
    private boolean isMuteTogglePressedState = false;

    /// Creates a `WorldState` with the supplied configuration.
    ///
    /// @param inputHandler the source of player input
    /// @param gameStore the persistent player and score store
    /// @param difficulty the game difficulty
    public WorldState(
        final InputHandler inputHandler,
        final GameStore gameStore,
        final Difficulty difficulty
    ) {
        this.inputHandler = inputHandler;
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        player = new Player(this, new Position(Constants.MIDDLE_X, Constants.MIDDLE_Y), inputHandler);
        objects = new HashSet<>();
        objects.add(player);

        creatBackGroundStars();

        updatableObjects = new HashSet<>();
        updatableObjects.add(player);
        asteroidGenerator = new Generate<>(new AsteroidSpawner());
        alienGenerator = new Generate<>(new AlienSpawner(this));
        bossAlienGenerator = new Generate<>(new BossAlienSpawner(this));
        gameStartTime = System.currentTimeMillis();
        this.leaderBoardStore = gameStore;
    }

    /// Initializes background planets and the explosion collection.
    private void creatBackGroundStars() {
        backgroundObjects = new HashSet<>();
        backgroundUpdatableObjects = new HashSet<>();

        explosionObjects = new HashSet<>();

        Stream
            .of(Color.CYAN, Color.RED, Color.GREEN)
            .forEach(color -> {
                final Planet planet = new Planet(
                    new Position(Math.random() * Constants.WIDTH, Math.random() * Constants.HEIGHT),
                    Velocity.ZERO,
                    color
                );
                backgroundObjects.add(planet);
                backgroundUpdatableObjects.add(planet);
            });
    }

    /// Returns the configuration for the current game level.
    ///
    /// @return the configuration for the current game level
    public GameLevel gameLevel() {
        return Constants.GAME_LEVELS.get(Math.clamp(level, 0, Constants.GAME_LEVELS.size()));
    }

    /// Creates player bullets according to input, stamina, and cooldowns.
    private void handleShooting() {
        if (player.isDead()) {
            return;
        }

        final boolean superShootPressed = inputHandler.isSuperShootPressed();
        final boolean shootPressed = inputHandler.isShootPressed();
        final boolean continuousFireAvailable = player.updateContinuousFire(superShootPressed);
        if (!superShootPressed && !shootPressed) {
            return;
        }

        (continuousFireAvailable ? player.shootIgnoreCoolDown() : shootPressed ? player.shoot() : Stream.<Bullet>empty())
            .filter(GameObject.class::isInstance)
            .forEach(bullet -> {
                objects.add((GameObject) bullet);
                updatableObjects.add(bullet);
            });
    }

    /// Adds bullets fired by active aliens to the world.
    private void handleAlienShooting() {
        // Collect new bullets into a separate list first to avoid ConcurrentModificationException
        // (we can't add to 'objects' while iterating over it)
        objects
            .stream()
            .filter(Objects::nonNull)
            .filter(GameObject::isAlive)
            .filter(Alien.class::isInstance)
            .map(SelfDefendable.class::cast)
            .flatMap(SelfDefendable::shoot)
            .filter(GameObject.class::isInstance)
            .collect(Collectors.toSet())
            .forEach(bullet -> {
                objects.add((GameObject) bullet);
                updatableObjects.add(bullet);
            });
    }
    //pausedPressed

    /// Spawns enemies using level settings and difficulty-adjusted delays.
    private void handleSpawning() {
        final GameLevel gameLevel = Constants.GAME_LEVELS.get(level);

        asteroidGenerator.generate(difficulty.scaleSpawnDelay(Constants.SPAWN_DELAY));

        final AlienConstants alienConstants = gameLevel.alien();
        alienGenerator.generate(
            difficulty.scaleSpawnDelay(alienConstants.spawnInitialDelay()),
            difficulty.scaleSpawnDelay(alienConstants.spawnDelay())
        );

        final AlienConstants bossAlienConstants = gameLevel.bossAlien();
        bossAlienGenerator.generate(
            difficulty.scaleSpawnDelay(bossAlienConstants.spawnInitialDelay()),
            difficulty.scaleSpawnDelay(bossAlienConstants.spawnDelay())
        );
    }

    /// Advances the active and background objects by one frame.
    private void updateAll() {
        backgroundUpdatableObjects.forEach(Updatable::update);
        updatableObjects.forEach(Updatable::update);
    }

    /// Checks whether two distinct, non-null objects overlap.
    ///
    /// @param a the first game object
    /// @param b the second game object
    /// @return `true` if the objects overlap
    private boolean checkCollision(final GameObject a, final GameObject b) {
        if (a == b || a == null || b == null) {
            return false;
        }

        final double collisionDistance = a.getRadius() + b.getRadius();
        return a.getPosition().minus(b.getPosition()).getSpeed() <= collisionDistance;
    }

    /// Detects object collisions and dispatches collision responses.
    private void handleCollisions() {
        final List<GameObject> livingObjects = objects
            .stream()
            .filter(GameObject::isAlive)
            .toList();

        IntStream
            .range(0, livingObjects.size())
            .forEach(outerIndex -> {
                IntStream
                    .range(outerIndex + 1, livingObjects.size())
                    .forEach(innerIndex -> {
                        final GameObject a = livingObjects.get(outerIndex);
                        final GameObject b = livingObjects.get(innerIndex);
                        if (checkCollision(a, b)) {
                            a.collide(b);
                            b.collide(a);
                        }

                    });
            });
    }

    /// Removes destroyed objects and applies scoring and explosion effects.
    private void removeDeadObjects() {
        // Count asteroids killed by player bullets this frame using a stream filter.
        // Only asteroids with killedByBullet=true contribute to score —
        // those that flew off-screen or were destroyed by other asteroids don't count.
        int shotAsteroids = (int) objects.stream()
            .filter(GameObject::isDead)
            .filter(obj -> obj instanceof Asteroid asteroid && asteroid.wasKilledByBullet())
            .count();
        player.incrementScore(shotAsteroids);

        objects.stream()
            .filter(GameObject::isDead)
            .filter(Predicate.not(Bullet.class::isInstance))
            .map(Explosion::new)
            .forEach(explosion -> {
                explosionObjects.add(explosion);
                updatableObjects.add(explosion);
            });

        // removeIf modifies the list in-place, removing all dead objects
        objects.removeIf(GameObject::isDead);
        explosionObjects.removeIf(obj -> obj instanceof GameObject go && go.isDead());
        backgroundObjects.removeIf(obj -> obj instanceof GameObject go && go.isDead());
        updatableObjects.removeIf(obj -> obj instanceof GameObject go && go.isDead());
    }

    /// Handles Escape, gamepad, pause, and mute input, then advances an unpaused world.
    public void updateState() {
        if (inputHandler.isEscapePressed()) {
            player.die();
        }

        inputHandler.updateGamePad();
        final boolean pausedPressed = inputHandler.isPausedPressed();
        if (pausedPressed != lastIsPressedState) {
            lastIsPressedState = pausedPressed;
            if (pausedPressed) {
                isPaused = !isPaused;
            }
        }

        if (inputHandler.isMuteTogglePressed()) {
            if (!isMuteTogglePressedState) {
                SoundManager.setMuted(!Settings.muted);
                isMuteTogglePressedState = true;
            }
        } else {
            isMuteTogglePressedState = false;
        }
        SoundManager.togglePauseLooping(isPaused);

        if (isPaused) {
            player.suspendContinuousFireTimer();
            return;
        }

        handleShooting();
        handleAlienShooting();
        handleSpawning();
        updateAll();
        handleCollisions();
        removeDeadObjects();
        levelUpdate();
    }

    /// Updates the level from the score and applies level-up effects.
    private void levelUpdate() {
        if (player.isDead()) {
            return;
        }

        final int score = player.getScore();
        if (score > 80_000) {
            if ((score - 80_000) % 5000 < 10) {
                SoundManager.play(SoundLoopKey.BACK_GROUND);
                player.setHealth(Math.clamp((int) (player.getHealth() * 1.2), 10, 100));
            }
            level = 14;
        } else if (score > 70_000) {
            level = 14;
        } else if (score > 60_000) {
            level = 13;
        } else if (score > 50_000) {
            level = 12;
        } else if (score > 40_000) {
            level = 11;
        } else if (score > 31_000) {
            level = 10;
        } else if (score > 26_000) {
            level = 9;
        } else if (score > 21_000) {
            level = 8;
        } else if (score > 15_000) {
            level = 7;
        } else if (score > 10_000) {
            level = 6;
        } else if (score > 6_000) {
            level = 5;
        } else if (score > 2_500) {
            level = 4;
        } else if (score > 1500) {
            level = 3;
        } else if (score > 800) {
            level = 2;
        } else if (score > 300) {
            level = 1;
        }

        if (lastLevel != level) {
            lastLevel = level;
            SoundManager.play(SoundEffectKey.LEVEL_UP);
            SoundManager.play(SoundLoopKey.BACK_GROUND);
            player.setHealth(Math.clamp((int) (player.getHealth() * 1.1), 10, 100));
        }
    }

    /// Pauses the game simulation.
    public void pause() {
        isPaused = true;
    }

    /// Schedules entity creation using initial and repeat delays.
    ///
    /// @param <EntityType> the type of value or entity produced
    private class Generate<EntityType extends GameObject> {

        private final Spawner<EntityType> spawner;
        long lastSpawnTime = 0;

        /// Creates a `Generate` with the supplied configuration.
        ///
        /// @param spawner the spawner
        private Generate(final Spawner<EntityType> spawner) {
            this.spawner = spawner;
        }

        /// Spawns an entity when the initial and repeat delays have elapsed.
        ///
        /// @param spawnDelay the minimum interval between spawns in milliseconds
        final void generate(final long spawnDelay) {
            generate(0, spawnDelay);
        }

        /// Spawns an entity when the initial and repeat delays have elapsed.
        ///
        /// @param spawnInitialDelay the delay after game start before spawning, in milliseconds
        /// @param spawnDelay the minimum interval between spawns in milliseconds
        final void generate(final long spawnInitialDelay, final long spawnDelay) {
            final long currentTime = System.currentTimeMillis();
            final long timeSinceStart = currentTime - gameStartTime;

            if (timeSinceStart < spawnInitialDelay || currentTime - lastSpawnTime < spawnDelay) {
                return;
            }

            final var entity = spawner.spawn(player);
            objects.add(entity);
            updatableObjects.add(entity);
            lastSpawnTime = currentTime;
        }
    }
}
