package com.github.noamm9.features.impl.visual

import com.github.noamm9.config.types.ColorSetting
import com.github.noamm9.config.types.SliderSetting
import com.github.noamm9.config.types.ToggleSetting
import com.github.noamm9.event.impl.CheckEntityGlowEvent
import com.github.noamm9.event.impl.CheckEntityRenderEvent
import com.github.noamm9.features.Feature
import com.github.noamm9.utils.location.LocationUtils
import com.github.noamm9.utils.PartyUtils
import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.world.entity.Entity
import java.awt.Color

/**
 * @see com.github.noamm9.mixin.MixinEntityRenderer
 * @see com.github.noamm9.mixin.MixinEntityRenderDispatcher
 * @see com.github.noamm9.mixin.MixinSubmitNodeCollection
 * @see com.github.noamm9.mixin.MixinItemFeatureRenderer
 * @see com.github.noamm9.mixin.MixinLocalPlayer
 */
object PlayerOpacity: Feature("Makes nearby players transparent so they don't block your view.") {
    private val dungeonOnly by ToggleSetting("Dungeons only").withDescription("Only enables this feature inside dungeons.")
    private val distance by SliderSetting("Distance", 3f, 1f, 32f, 0.1f).withDescription("How close a player has to be to become transparent.")
    private val opacity by SliderSetting("Opacity", 30, 0, 100, 1, "%").withDescription("0% hides them completely.")

    //#if CHEAT
    private val clickThrough by ToggleSetting("Click Through").withDescription("Lets you hit and interact with whatever is behind transparent players.")
    //#endif

    private val excludeParty by ToggleSetting("Exclude party").withDescription("Excludes party members from being hidden.")

    private val highlightParty by ToggleSetting("Higlight party").withDescription("Make outline around party members.")
    private val outlineColor by ColorSetting("Highlight color", Color(0, 0, 255, 0)).showIf{ highlightParty.value }

    private val hideNametags by ToggleSetting("Hide Nametags").withDescription("Hides the nametag of every other player, at any distance.")

    override fun init() {
        register<CheckEntityRenderEvent> {
            if (opacity.value != 0) return@register
            if (! isNearby(event.entity)) return@register
            event.isCanceled = true
        }
        register<CheckEntityGlowEvent> {
            if (! highlightParty.value) return@register
            if (event.entity !is AbstractClientPlayer) return@register
            if (event.entity.uuid.version() != 4) return@register
            if (event.entity == player) return@register
            if (! PartyUtils.isMember(event.entity.gameProfile.name)) return@register

            event.color = outlineColor.value
        }
    }

    @JvmStatic
    fun getOpacity(entity: Entity): Float {
        if (! enabled) return 1f
        if (! isNearby(entity)) return 1f
        return opacity.value / 100f
    }

    //#if CHEAT
    @JvmStatic
    fun shouldClickThrough(entity: Entity) = clickThrough.value && getOpacity(entity) < 1f
    //#endif

    @JvmStatic
    fun shouldHideNametag(entity: Entity): Boolean {
        if (! enabled || ! hideNametags.value) return false
        if (dungeonOnly.value && ! LocationUtils.inDungeon) return false
        if (entity !is AbstractClientPlayer) return false
        if (entity == player) return false
        if (entity.uuid.version() != 4) return false
        if (excludeParty.value && PartyUtils.isMember(entity.gameProfile.name)) return false
        return true
    }

    private fun isNearby(entity: Entity): Boolean {
        if (dungeonOnly.value && ! LocationUtils.inDungeon) return false
        if (entity !is AbstractClientPlayer) return false
        if (entity == player) return false
        if (entity.uuid.version() != 4) return false
        if (excludeParty.value && PartyUtils.isMember(entity.gameProfile.name)) return false
        if (entity.distanceToSqr(player) > distance.value * distance.value) return false
        return true
    }
}