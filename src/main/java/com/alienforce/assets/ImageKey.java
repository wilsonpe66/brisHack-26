package com.alienforce.assets;

/// Identifies the bundled image resources.
public enum ImageKey implements AssetKey {
    ICON_16("icon/16.png"),
    ICON_32("icon/32.png"),
    ICON_64("icon/64.png"),
    EXPLOSION_1("explosion/1.png"),
    EXPLOSION_2("explosion/2.png"),
    EXPLOSION_3("explosion/3.png"),
    ALIEN("shipGreen_manned.png"),
    ALIEN_BOSS_1("boss-alien/1.png"),
    ALIEN_BOSS_2("boss-alien/2.png"),
    ALIEN_BOSS_3("boss-alien/3.png"),
    ALIEN_BOSS_4("boss-alien/4.png"),
    ALIEN_BOSS_5("boss-alien/5.png"),
    ASTEROID_1("asteroid/1.png"),
    ASTEROID_2("asteroid/2.png"),
    ASTEROID_3("asteroid/3.png"),
    ASTEROID_4("asteroid/4.png"),
    PLANET_1("planet/ocean.png"),
    PLANET_2("planet/rocky.png"),
    PLANET_3("planet/volcanic.png"),
    PLANET_4("planet/iron-dune.png"),
    PLANET_5("planet/pelagos.png"),
    PLANET_6("planet/cryostone.png"),
    PLANET_7("planet/aerion.png"),
    PLANET_8("planet/verdantis.png"),
    SPACE_SHIP_1("spaceship/1.png"),
    SPACE_SHIP_2("spaceship/2.png"),
    SPACE_SHIP_3("spaceship/3.png"),
    SPACE_SHIP_4("spaceship/4.png"),
    SPACE_SHIP_5("spaceship/5.png"),
    SPACE_SHIP_6("spaceship/6.png"),
    BULLET_1("missile/1.png"),
    BULLET_2("missile/2.png"),
    BULLET_3("missile/3.png"),
    BULLET_4("missile/4.png"),
    BULLET_5("missile/5.png"),
    BULLET_6("missile/6.png");

    final String resourceId;

    /// Associates an image key with its path beneath the images resource folder.
    ///
    /// @param resourceId the resource id
    ImageKey(final String resourceId) {
        this.resourceId = resourceId;
    }

    /// Returns the classpath resource identifier.
    ///
    /// @return the classpath resource identifier
    @Override
    public String resourceId() {
        return resourceId;
    }
}
