package com.aggro1025.jeopda.ui.folder

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.aggro1025.jeopda.R
import com.aggro1025.jeopda.ui.theme.FolderTheme
import kotlin.math.sin

private data class CharacterPose(
    val imageId: Int,
    val origin: Offset,
    val height: Float,
    val eyes: List<Offset>,
    val scarfOrTail: Offset,
    val ear: Offset? = null,
    val handOrPage: Offset? = null,
)

private data class CharacterPair(val boy: CharacterPose, val fox: CharacterPose)

private fun FolderTheme.characterPair() = when (this) {
    FolderTheme.STAR_NAP -> CharacterPair(
        CharacterPose(R.drawable.star_nap_boy, Offset(122f, 124f), 76f,
            listOf(Offset(.43f, .44f), Offset(.59f, .36f)), Offset(.19f, .72f)),
        CharacterPose(R.drawable.star_nap_fox, Offset(198f, 158f), 42f,
            listOf(Offset(.15f, .65f), Offset(.33f, .71f)), Offset(.81f, .77f), Offset(.19f, .20f)),
    )
    FolderTheme.STAR_STORY -> CharacterPair(
        CharacterPose(R.drawable.star_story_boy, Offset(118f, 116f), 84f,
            listOf(Offset(.55f, .42f), Offset(.70f, .41f)), Offset(.15f, .71f),
            handOrPage = Offset(.78f, .56f)),
        CharacterPose(R.drawable.star_story_fox, Offset(190f, 158f), 43f,
            listOf(Offset(.14f, .61f), Offset(.32f, .66f)), Offset(.80f, .77f), Offset(.18f, .19f)),
    )
    FolderTheme.STAR_CATCH -> CharacterPair(
        CharacterPose(R.drawable.star_catch_boy, Offset(118f, 111f), 88f,
            listOf(Offset(.684f, .307f)), Offset(.19f, .72f), handOrPage = Offset(.90f, .35f)),
        CharacterPose(R.drawable.star_catch_fox, Offset(205f, 137f), 63f,
            listOf(Offset(.267f, .15f)), Offset(.81f, .80f), Offset(.60f, .15f), Offset(.18f, .86f)),
    )
    else -> CharacterPair(
        CharacterPose(R.drawable.star_friend_boy, Offset(119f, 113f), 87f,
            listOf(Offset(.729f, .31f)), Offset(.14f, .79f)),
        CharacterPose(R.drawable.star_friend_fox, Offset(202f, 148f), 54f,
            listOf(Offset(.266f, .165f)), Offset(.88f, .80f), Offset(.64f, .12f)),
    )
}

internal class TravelCharacters private constructor(
    private val theme: FolderTheme,
    private val pair: CharacterPair,
    boy: Bitmap,
    fox: Bitmap,
    awakeBoy: Bitmap?,
    awakeFox: Bitmap?,
    yawningBoy: Bitmap?,
) {
    private val boySprite = PaintedSprite(boy, pair.boy.origin, pair.boy.height)
    private val foxSprite = PaintedSprite(fox, pair.fox.origin, pair.fox.height)
    private val awakeBoySprite = awakeBoy?.let { PaintedSprite(it, pair.boy.origin, pair.boy.height) }
    private val awakeFoxSprite = awakeFox?.let { PaintedSprite(it, pair.fox.origin, pair.fox.height) }
    private val yawningBoySprite = yawningBoy?.let { PaintedSprite(it, pair.boy.origin, pair.boy.height) }

    fun draw(
        scope: DrawScope, gaze: Offset, time: Float, petting: Boolean, asleep: Boolean,
        yawning: Boolean, holding: Boolean, pawAge: Float, pages: Int, pageAge: Float, boyReactionAge: Float,
    ) {
        val eyes = Offset((gaze.x - 193f).coerceIn(-160f, 160f) / 160f,
            (gaze.y - 106f).coerceIn(-130f, 130f) / 130f)
        val nap = theme == FolderTheme.STAR_NAP
        val story = theme == FolderTheme.STAR_STORY
        val catch = theme == FolderTheme.STAR_CATCH
        val boy = pair.boy
        val fox = pair.fox
        val progress = (boyReactionAge / .66f).coerceIn(0f, 1f)
        val reaction = if (progress < 1f) sin(progress * kotlin.math.PI).toFloat() else 0f
        val scarfFlick = if (progress < 1f) sin(progress * kotlin.math.PI * 2f).toFloat() * reaction * 3.2f else 0f
        val boySleeping = nap && asleep
        val boyBlink = !boySleeping && (time % 3.4f > 3.10f || boyReactionAge in .13f..0.23f)
        val boyRegions = buildList {
            boy.eyes.forEach { eye ->
                add(Region(eye, Offset(.061f, .071f), if (boyBlink || boySleeping) Offset.Zero else eyes * .83f,
                    blink = boyBlink))
            }
            add(Region(boy.scarfOrTail, Offset(.30f, .23f), Offset(sin(time * 1.4f) * 1.5f,
                sin(time * 2.1f) * (if (boySleeping) 3.4f else 5.6f) + scarfFlick)))
            if (yawning) add(Region(Offset(.54f, .43f), Offset(.17f, .18f), Offset(1.4f, -2.8f)))
            if (story && boy.handOrPage != null) {
                val turn = if (pageAge < .5f) sin(pageAge * 6.28f) * 3.1f else 0f
                add(Region(boy.handOrPage, Offset(.25f, .15f), Offset(turn + if (pages % 2 == 0) 0f else -1.1f, -turn)))
            }
            if (catch && holding && boy.handOrPage != null) {
                add(Region(boy.handOrPage, Offset(.31f, .34f), Offset(-7f, 13f)))
            }
        }
        val foxSleeping = story || nap && (asleep || petting)
        val foxRegions = buildList {
            fox.eyes.forEach { eye ->
                add(Region(eye, Offset(.077f, .07f), if (foxSleeping) Offset.Zero else eyes * .75f,
                    blink = !foxSleeping && (petting || time % 4.1f > 3.82f)))
            }
            fox.ear?.let { add(Region(it, Offset(.20f, .24f), Offset(if (petting) sin(time * 13f) * 2.8f else sin(time * 3.4f) * 1.7f, 0f))) }
            add(Region(fox.scarfOrTail, Offset(.30f, .30f),
                Offset(sin(time * 1.6f) * 1.2f, sin(time * if (petting) 11f else 2.2f) * if (petting) 5.2f else 4.0f)))
            if (catch && pawAge < .68f && fox.handOrPage != null) {
                val reach = sin(pawAge / .68f * kotlin.math.PI).toFloat()
                add(Region(fox.handOrPage, Offset(.24f, .20f), Offset(-4.8f * reach, -5.2f * reach)))
            }
        }
        val boyFrame = when {
            yawning && yawningBoySprite != null -> yawningBoySprite
            !asleep && awakeBoySprite != null -> awakeBoySprite
            else -> boySprite
        }
        val foxFrame = if (!asleep && !petting) awakeFoxSprite ?: foxSprite else foxSprite
        val feet = boy.origin + Offset(boy.height * .45f, boy.height - 2f)
        // Anchor the relaxed idle motion at the characters' feet so the painted
        // poses stay on the ground instead of floating up and down.
        val boyBreath = sin(time * 1.7f) * (if (boySleeping) .042f else .028f)
        val boySway = sin(time * 1.2f) * (if (boySleeping) 1.6f else 3.4f)
        scope.withTransform({
            translate(0f, -reaction * 2.6f)
            rotate(boySway - reaction * 5.2f, feet)
            scale(1f, 1f + boyBreath, feet)
        }) { boyFrame.draw(this, boyRegions) }

        val foxFeet = fox.origin + Offset(fox.height * .5f, fox.height - 2f)
        val foxBreath = sin(time * 1.9f) * (if (foxSleeping) .052f else .038f)
        scope.withTransform({
            if (!foxSleeping) rotate(sin(time * 1.5f) * 2.4f, foxFeet)
            scale(1f, 1f + foxBreath, foxFeet)
        }) { foxFrame.draw(this, foxRegions) }
    }

    companion object {
        fun load(resources: android.content.res.Resources, theme: FolderTheme): TravelCharacters {
            val pair = theme.characterPair()
            return TravelCharacters(theme, pair,
                BitmapFactory.decodeResource(resources, pair.boy.imageId),
                BitmapFactory.decodeResource(resources, pair.fox.imageId),
                if (theme == FolderTheme.STAR_NAP) BitmapFactory.decodeResource(resources, R.drawable.star_nap_boy_awake) else null,
                if (theme == FolderTheme.STAR_NAP) BitmapFactory.decodeResource(resources, R.drawable.star_nap_fox_awake) else null,
                if (theme == FolderTheme.STAR_NAP) BitmapFactory.decodeResource(resources, R.drawable.star_nap_boy_yawn) else null)
        }
    }
}

@Composable
internal fun rememberTravelCharacters(theme: FolderTheme): TravelCharacters {
    val resources = LocalContext.current.resources
    return remember(resources, theme) { TravelCharacters.load(resources, theme) }
}

/** Deforms each painted region in place. The complete sprite is sampled once, so seams and duplicate features stay hidden. */
private data class Region(
    val center: Offset,
    val radius: Offset,
    val move: Offset,
    val blink: Boolean = false,
)

private class PaintedSprite(private val image: Bitmap, private val origin: Offset, private val height: Float) {
    private val divisions = 48
    private val width = height * image.width / image.height
    private val vertices = FloatArray((divisions + 1) * (divisions + 1) * 2)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun draw(scope: DrawScope, regions: List<Region>) {
        val stride = divisions + 1
        for (row in 0..divisions) {
            val v = row.toFloat() / divisions
            for (column in 0..divisions) {
                val u = column.toFloat() / divisions
                var x = origin.x + width * u
                var y = origin.y + height * v
                for (region in regions) {
                    val dx = (u - region.center.x) / region.radius.x
                    val dy = (v - region.center.y) / region.radius.y
                    val weight = (1f - dx * dx - dy * dy).coerceAtLeast(0f)
                    val ease = weight * weight
                    x += region.move.x * ease
                    y += region.move.y * ease
                    if (region.blink) y -= (v - region.center.y) * height * .62f * weight
                }
                val index = (row * stride + column) * 2
                vertices[index] = x
                vertices[index + 1] = y
            }
        }
        scope.drawContext.canvas.nativeCanvas.drawBitmapMesh(image, divisions, divisions, vertices, 0, null, 0, paint)
    }
}
